// Lecture de l'écran et gestes, sur n'importe quel téléphone simulé.
// Compose dessine dans un canvas, mais décrit l'écran dans un arbre d'accessibilité (textes, rôles, positions) :
// on y lit ce qui est affiché, et on appuie à l'endroit indiqué, comme un doigt.
// « phone » (iphone.mjs, mac.mjs, chrome.mjs, app.mjs) : open, readScreen, tap, type, scroll, screenshot, close,
// startOnly (s'arrêter une fois les joueurs ajoutés), et ce qui est propre au web : evaluate (code exécuté dans la page).

export const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

// Éléments affichés, du plus profond au plus englobant ; exécuté dans la page.
export const READ_SCREEN = `
    const found = []
    const walk = (node) => {
        for (const e of node.children) {
            const text = e.getAttribute('aria-label') || [...e.childNodes].filter((n) => n.nodeType === 3).map((n) => n.data).join('').trim()
            const r = e.getBoundingClientRect()
            if (text && r.width > 0 && r.height > 0) {
                found.push({ text, role: e.getAttribute('role') || '', disabled: e.getAttribute('aria-disabled') === 'true',
                    x: r.x + r.width / 2, y: r.y + r.height / 2 })
            }
            if (e.shadowRoot) walk(e.shadowRoot)
            walk(e)
        }
    }
    if (document.body) walk(document.body)
    return { elements: found, height: innerHeight, width: innerWidth }`

// Volet ouvert : tant que son animation tourne, même quand il paraît arrivé, il prend tout appui pour le début d'un
// glissement, et le bouton touché ne reçoit rien. Compté en images dessinées, pas en temps : un téléphone lent en
// dessine moins, et son animation dure plus longtemps. Renvoie false si le volet bouge encore après 20 s.
const SHEET_HANDLE = 'Poignée de déplacement'
const STILL_FRAMES = 30
const SHEET_READY = `
    const read = () => {${READ_SCREEN}}
    const deadline = performance.now() + 20000
    let last = ''
    for (let still = 0; still < ${STILL_FRAMES}; still++) {
        if (performance.now() > deadline) return false
        await new Promise(requestAnimationFrame)
        const now = JSON.stringify(read())
        if (now !== last) still = 0
        last = now
    }
    return true`

const COLLECT_ERRORS = `
    if (window.scenarioErrors) return
    window.scenarioErrors = []
    addEventListener('error', (e) => window.scenarioErrors.push(e.message + ' ' + String(e.error?.stack).slice(0, 300)))`

// Clavier demandé par la case en cours de saisie, cherchée jusque dans les « shadow roots » de Compose.
const FOCUSED_KEYBOARD = `
    let element = document.activeElement
    while (element?.shadowRoot?.activeElement) element = element.shadowRoot.activeElement
    return element?.inputMode ?? ''`

export function screenOf(phone) {
    // Pendant un chargement, la page peut disparaître en pleine lecture : on relit.
    const readScreen = async (attempts = 5) => {
        try {
            return await phone.readScreen()
        } catch (error) {
            if (attempts <= 1) throw error
            await sleep(1000)
            // Simulateur muet : une seule relecture, chacune prend deux minutes.
            return readScreen(error.simulator ? 1 : attempts - 1)
        }
    }

    async function step(name, action) {
        const startedAt = Date.now()
        try {
            // Relu dans la page en cas d'échec.
            await phone.evaluate?.(COLLECT_ERRORS).catch(() => {})
            await action()
            console.log(`✓ ${name} (${((Date.now() - startedAt) / 1000).toFixed(1)} s)`)
        } catch (error) {
            const screen = await readScreen().catch(() => null)
            console.log(`Erreurs : ${await phone.evaluate?.('return JSON.stringify(window.scenarioErrors)').catch(String)}`)
            console.log(`Écran : ${screen?.elements.map((e) => `[${e.role}] ${e.text}`).join(' | ')}`)
            await phone.screenshot('echec').catch(() => {})
            throw Object.assign(new Error(`${name} : ${error.message}`), { simulator: error.simulator })
        }
    }

    // Le navigateur peut couper l'affichage : l'appli recharge alors la page.
    // Comme un joueur, on reprend l'action, trois essais au plus ; toute autre erreur reste un échec.
    // [action] reçoit true quand elle reprend : l'écran rouvert dépend du moment de la coupure.
    let watchReload = false
    const pageReloaded = () => phone.evaluate('return !window.scenarioErrors')
    async function redoAfterReload(action, attempt = 1) {
        if (!phone.evaluate) return action(false)
        await phone.evaluate(COLLECT_ERRORS)
        watchReload = true
        try {
            return await action(attempt > 1)
        } catch (error) {
            watchReload = false
            await see(/./) // la nouvelle page est affichée
            if (attempt >= 3 || !(await pageReloaded())) throw error
            console.log('Page rechargée pendant la saisie : on recommence')
        } finally {
            watchReload = false
        }
        return redoAfterReload(action, attempt + 1)
    }

    // Attend qu'un élément soit affiché.
    // Délai long (sauf « patience » du téléphone) : sur un simulateur lent, un rechargement de la page prend plus d'une minute.
    async function see(text, { role, notRole, timeout = phone.patience ?? 90000 } = {}) {
        const matches = text instanceof RegExp ? (t) => text.test(t) : (t) => t === text
        const deadline = Date.now() + timeout
        while (Date.now() < deadline) {
            if (watchReload && (await pageReloaded().catch(() => false))) throw new Error('page rechargée')
            const screen = await readScreen()
            const found = screen.elements.find((e) => matches(e.text) && (!role || e.role === role) && (!notRole || e.role !== notRole))
            if (found) return { ...found, screen }
            await sleep(300)
        }
        throw new Error(`« ${text} » absent de l'écran`)
    }

    // L'appli Android ne décrit que la partie visible de l'écran : on fait défiler jusqu'à l'élément.
    async function find(text, options) {
        for (let i = 0; phone.visibleOnly && i < 6; i++) {
            const e = await see(text, { ...options, timeout: 3000 }).catch(() => null)
            if (e) return { ...e, scrolled: i > 0 }
            await phone.scroll(250, await readScreen())
            await sleep(500)
        }
        return { ...(await see(text, options)), scrolled: Boolean(phone.visibleOnly) }
    }

    async function tap(text, options) {
        let e = await find(text, options)
        let { scrolled } = e
        // En haut et en bas de l'écran, les boutons de l'appli ne défilent pas : l'appui se fait où ils sont.
        for (let i = 0; i < 6 && (e.y < 20 || e.y > e.screen.height - 20); i++) {
            await phone.scroll(e.y > e.screen.height / 2 ? 250 : -250, e.screen)
            scrolled = true
            await sleep(500)
            e = await see(text, options)
        }
        // Un bouton peut rester inactif le temps que la saisie soit prise en compte.
        for (let i = 0; i < 10 && e.disabled; i++) {
            await sleep(300)
            e = await see(text, options)
        }
        if (e.disabled) throw new Error(`« ${text} » est inactif`)
        // Une feuille qui s'ouvre ou s'agrandit déplace ses boutons, et un appui sur une page qui défile encore ne fait
        // que l'arrêter : attendre qu'ils ne bougent plus. Appli Android, lente à lire : seulement après un défilement.
        for (let i = 0; (phone.evaluate || scrolled) && i < 10; i++) {
            const { x, y } = e
            await sleep(150)
            e = await see(text, options)
            if (e.x === x && e.y === y) break
        }
        if (phone.evaluate && e.screen.elements.some((s) => s.text === SHEET_HANDLE)) {
            if (!(await phone.evaluate(SHEET_READY))) throw new Error(`« ${text} » : le volet bouge encore`)
            e = await see(text, options)
        }
        await phone.tap(e.x, e.y)
        await sleep(500)
    }

    // Un simulateur peut mettre plusieurs secondes à réagir.
    async function gone(text, timeout = 40000) {
        const deadline = Date.now() + timeout
        while ((await readScreen()).elements.some((e) => e.text === text)) {
            if (Date.now() > deadline) throw new Error(`« ${text} » est resté à l'écran`)
            await sleep(300)
        }
    }

    const isShown = (text, timeout = 1500) => see(text, { timeout }).then(() => true, () => false)

    // Score au clavier, dans la case de [name].
    async function typePoints(name, points) {
        await tap(name, { role: 'textbox' })
        await phone.type(points)
        // Une valeur inconnue du navigateur (« number ») afficherait le clavier complet.
        const keyboard = await phone.evaluate?.(FOCUSED_KEYBOARD)
        if (phone.evaluate && !['decimal', 'numeric'].includes(keyboard)) throw new Error(`clavier non numérique : ${keyboard}`)
    }

    // Attendre la nouvelle page : un téléphone lent affiche encore l'ancienne pendant quelques secondes.
    async function reload() {
        await phone.evaluate('window.beforeReload = true; setTimeout(() => location.reload(), 200)')
        const deadline = Date.now() + 90000
        while (await phone.evaluate('return window.beforeReload === true').catch(() => true)) {
            if (Date.now() > deadline) throw new Error('page non rechargée')
            await sleep(500)
        }
    }

    return { step, redoAfterReload, see, find, tap, gone, isShown, typePoints, reload }
}
