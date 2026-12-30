// Test de fumée de la version web, lancé par la CI sur le site produit (web/build/dist/wasmJs/productionExecutable).
// Sert le site avec les en-têtes de _headers, l'ouvre dans Chrome sans écran et vérifie :
// - aucune erreur JavaScript ni erreur dans la console ;
// - la page est isolée (nécessaire à la base SQLite) ;
// - la base tableur-plus.db est créée dans l'espace de fichiers privé du site (OPFS), même si le fichier auxiliaire de SQLite
//   arrive lentement (visite à part, réseau lent simulé), et survit au rechargement ;
// - si la base ne s'ouvre pas (visite à part), un message le dit, et « Réessayer » relance l'appli ;
// - si le navigateur coupe l'affichage graphique (visite à part), la page se recharge et rouvre le même écran ;
// - l'adresse d'une partie ou d'une série introuvable ramène à l'accueil (visites à part) ;
// - une sauvegarde s'importe, puis s'enregistre en téléchargement si le navigateur n'a pas de fenêtre d'enregistrement,
//   comme Safari et Firefox (visite à part) ;
// - une nouvelle version du site est annoncée, et « Recharger » l'ouvre, même si une requête sans réponse retient
//   l'ancienne ; une page restée sur l'ancienne garde ses propres fichiers (visites à part) ;
// - la première installation n'est pas prise pour une nouvelle version (visite à part) ;
// - une page demandée pendant cette installation est prise en charge par la version hors ligne, mais jamais par celle
//   d'une autre version du site (visite à part) ;
// - le service worker est installé, tous les fichiers listés pour le hors ligne ;
// - le site se recharge sans réseau (version hors ligne), base comprise.
// Capture d'écran : smoke-screenshot.png.
import { createServer } from 'node:http'
import { readdir, readFile } from 'node:fs/promises'
import { extname, join, normalize } from 'node:path'
import { chromium } from 'playwright'

const root = process.argv[2] ?? '../build/dist/wasmJs/productionExecutable'
const port = 8123
const types = {
    '.html': 'text/html; charset=utf-8',
    '.js': 'text/javascript',
    '.mjs': 'text/javascript',
    '.wasm': 'application/wasm',
    '.css': 'text/css',
    '.json': 'application/json',
    '.ttf': 'font/ttf',
    '.xml': 'application/xml',
    '.cvr': 'application/octet-stream',
    '.png': 'image/png',
    '.svg': 'image/svg+xml',
    '.webmanifest': 'application/manifest+json',
}

// SQLite n'attend que 4 s son fichier auxiliaire : worker.js doit allonger ce délai.
let slow = false
let slowRequests = 0
let broken = false
let newVersion = false
// Requêtes gardées sans réponse tant que [release] n'est pas appelé : adresse → promesse.
const held = new Map()
function hold(url) {
    let release
    held.set(url, new Promise((resolve) => { release = resolve }))
    return () => { held.delete(url); release() }
}
const version = JSON.parse(await readFile(join(root, 'offline-files.json'), 'utf8')).version
const versioned = ['/sw.js', '/index.html', '/', '/offline-files.json', '/offline-icons.json']
const server = createServer(async (req, res) => {
    if (broken && req.url.includes('vfs=opfs')) {
        res.writeHead(404)
        res.end()
        return
    }
    if (slow && req.url.includes('vfs=opfs')) {
        slowRequests++
        await new Promise((resolve) => setTimeout(resolve, 6000))
    }
    if (req.url === '/sans-reponse') return
    await held.get(req.url)
    const path = decodeURIComponent(new URL(req.url, 'http://localhost').pathname)
    const file = join(root, normalize(path === '/' ? '/index.html' : path))
    try {
        let body = await readFile(file)
        // Même site sous une autre empreinte.
        if (newVersion && versioned.includes(path)) body = body.toString().replaceAll(version, 'nouvelle')
        res.writeHead(200, {
            'Content-Type': types[extname(file)] ?? 'application/octet-stream',
            'Cross-Origin-Opener-Policy': 'same-origin',
            'Cross-Origin-Embedder-Policy': 'require-corp',
            'X-Site': newVersion ? 'nouvelle' : 'ancienne',
        })
        res.end(body)
    } catch {
        res.writeHead(404)
        res.end()
    }
})
console.log(`Site : ${(await readdir(root)).join(', ')}`)
await new Promise((resolve) => server.listen(port, resolve))

const problems = []
let offline = false
const browser = await chromium.launch({ channel: 'chrome' })
const context = await browser.newContext({ viewport: { width: 412, height: 915 } })
const page = await context.newPage()
page.on('pageerror', (e) => problems.push(`Erreur JavaScript : ${e.message}`))
page.on('console', (m) => {
    console.log(`[console.${m.type()}] ${m.text()}`)
    // Les ressources introuvables sont signalées avec leur adresse par l'écouteur « response ».
    if (m.type() === 'error' && !m.text().startsWith('Failed to load resource')) problems.push(`Console : ${m.text()}`)
})
page.on('response', (r) => {
    if (r.status() >= 400) problems.push(`Ressource introuvable (${r.status()}) : ${r.url()}`)
})
// Les requêtes interrompues par un rechargement (net::ERR_ABORTED) ne sont pas des erreurs.
page.on('requestfailed', (r) => {
    const error = r.failure()?.errorText ?? ''
    if (!error.includes('ERR_ABORTED')) problems.push(`Requête échouée${offline ? ' hors ligne' : ''} (${error}) : ${r.url()}`)
})

const opfsFiles = (target = page) => target.evaluate(async () => {
    const names = []
    for await (const name of (await navigator.storage.getDirectory()).keys()) names.push(name)
    return names
})

async function waitForDatabase(target = page) {
    for (let i = 0; i < 60; i++) {
        if ((await opfsFiles(target)).some((n) => n.startsWith('tableur-plus.db'))) return true
        await target.waitForTimeout(500)
    }
    return false
}

// Réseau lent, dans un navigateur neuf ; sans service worker, qui fournirait le fichier depuis son cache.
async function checkSlowNetwork() {
    slow = true
    const slowContext = await browser.newContext({ serviceWorkers: 'block' })
    const slowPage = await slowContext.newPage()
    await slowPage.goto(`http://localhost:${port}/`)
    if (!(await waitForDatabase(slowPage))) problems.push('Réseau lent : base tableur-plus.db absente')
    if (slowRequests === 0) problems.push('Réseau lent non simulé : fichier auxiliaire de SQLite jamais demandé')
    await slowContext.close()
    slow = false
}

// Base impossible à ouvrir : le message remplace l'appli, puis « Réessayer » recharge la page.
async function checkDatabaseError() {
    broken = true
    const errorContext = await browser.newContext({ serviceWorkers: 'block', locale: 'en-US' })
    const errorPage = await errorContext.newPage()
    await errorPage.goto(`http://localhost:${port}/`)
    // Boutons lus dans l'arbre d'accessibilité de Compose.
    const retry = errorPage.getByRole('button', { name: 'Try again' })
    const shown = await retry.waitFor({ state: 'attached', timeout: 30000 }).then(() => true, () => false)
    if (shown) {
        await errorPage.screenshot({ path: 'smoke-database-error.png' })
        const box = await retry.boundingBox()
        broken = false
        // L'appui recharge la page : attendre la nouvelle avant de la lire.
        const reloaded = errorPage.waitForEvent('load', { timeout: 15000 }).then(() => true, () => false)
        await errorPage.mouse.click(box.x + box.width / 2, box.y + box.height / 2)
        if (!(await reloaded)) problems.push('« Réessayer » ne recharge pas la page')
        if (!(await waitForDatabase(errorPage))) problems.push('« Réessayer » ne relance pas l\'appli')
    } else {
        problems.push('Base impossible à ouvrir : aucun message')
    }
    broken = false
    await errorContext.close()
}

// Affichage graphique coupé par le navigateur (fréquent sur iPhone) : sans rechargement, l'écran resterait blanc.
async function checkDisplayLost() {
    const lostContext = await browser.newContext({ serviceWorkers: 'block', locale: 'en-US' })
    const lostPage = await lostContext.newPage()
    await lostPage.addInitScript(() => {
        const getContext = HTMLCanvasElement.prototype.getContext
        window.displays = new Set()
        HTMLCanvasElement.prototype.getContext = function (type, ...options) {
            const display = getContext.call(this, type, ...options)
            if (type.startsWith('webgl') && display) window.displays.add(display)
            return display
        }
    })
    await lostPage.goto(`http://localhost:${port}/#joueurs`)
    const shown = (name) => lostPage.getByRole('tab', { name, selected: true })
        .waitFor({ state: 'attached', timeout: 30000 }).then(() => true, () => false)
    if (!(await shown('Players'))) problems.push('Adresse #joueurs : écran des joueurs absent')
    // Première coupure juste après un changement d'écran : c'est le nouvel écran qui doit revenir.
    const tab = await lostPage.getByRole('tab', { name: 'History' }).boundingBox()
    await lostPage.mouse.click(tab.x + tab.width / 2, tab.y + tab.height / 2)
    // Deux fois : la seconde coupure, trop proche, attend avant de recharger.
    for (const attempt of [1, 2]) {
        const reloaded = lostPage.waitForEvent('load', { timeout: 20000 }).then(() => true, () => false)
        await lostPage.evaluate(() => window.displays.forEach((d) => d.getExtension('WEBGL_lose_context').loseContext()))
        if (!(await reloaded)) problems.push(`Affichage coupé (${attempt}) : page non rechargée`)
        if (!(await shown('History'))) problems.push(`Affichage coupé (${attempt}) : écran de l'historique non rouvert`)
    }
    await lostContext.close()
}

// Partie ou série supprimée, ouverte par son adresse : retour à l'accueil, au lieu d'une page vide.
async function checkMissing(address) {
    const missingContext = await browser.newContext({ serviceWorkers: 'block', locale: 'en-US' })
    const missingPage = await missingContext.newPage()
    await missingPage.goto(`http://localhost:${port}/#${address}`)
    const home = missingPage.getByRole('tab', { name: 'Home', selected: true })
    const shown = await home.waitFor({ state: 'attached', timeout: 30000 }).then(() => true, () => false)
    if (!shown) problems.push(`Adresse #${address}, introuvable : accueil absent`)
    await missingContext.close()
}

/** Touche un élément de Compose, trouvé dans son arbre d'accessibilité. */
async function tap(target, button) {
    await button.waitFor({ state: 'attached', timeout: 30000 })
    await target.waitForTimeout(500) // Fin des animations.
    const box = await button.boundingBox()
    await target.mouse.click(box.x + box.width / 2, box.y + box.height / 2)
}

// Sauvegarde sans fenêtre d'enregistrement : import d'une partie terminée, puis téléchargement depuis cette partie.
async function checkBackup() {
    const backupContext = await browser.newContext({ serviceWorkers: 'block', locale: 'en-US' })
    const backupPage = await backupContext.newPage()
    await backupPage.addInitScript(() => Object.defineProperty(window, 'showSaveFilePicker', { value: undefined }))
    try {
        await backupPage.goto(`http://localhost:${port}/`)
        const chooser = backupPage.waitForEvent('filechooser', { timeout: 40000 })
        await tap(backupPage, backupPage.getByRole('button', { name: 'Restore', exact: true }))
        await (await chooser).setFiles('backup.json')
        await backupPage.getByText(/Alice won/).first().waitFor({ state: 'attached', timeout: 30000 })
        await tap(backupPage, backupPage.getByRole('button', { name: 'Details' }))
        const download = backupPage.waitForEvent('download', { timeout: 40000 })
        await tap(backupPage, backupPage.getByRole('button', { name: 'Save', exact: true }))
        const saved = JSON.parse(await readFile(await (await download).path(), 'utf8'))
        const before = JSON.parse(await readFile('backup.json', 'utf8'))
        const names = (backup) => backup.players.map((p) => p.name).join()
        if (names(saved) !== names(before)) problems.push(`Sauvegarde : joueurs ${names(saved)}`)
        const scores = (backup) => JSON.stringify(backup.skyjo[0].rounds[0].scores.map((s) => s.cards))
        if (scores(saved) !== scores(before)) problems.push(`Sauvegarde : scores ${scores(saved)}`)
    } catch (error) {
        problems.push(`Sauvegarde : ${error.message}`)
    }
    await backupPage.screenshot({ path: 'smoke-backup.png' })
    await backupContext.close()
}

// Safari peut annoncer « installée » une première version qui a déjà pris la main : rien n'est à recharger.
async function checkFirstVisit() {
    const firstContext = await browser.newContext({ locale: 'en-US' })
    const firstPage = await firstContext.newPage()
    await firstPage.addInitScript(() => {
        const listen = ServiceWorker.prototype.addEventListener
        const state = Object.getOwnPropertyDescriptor(ServiceWorker.prototype, 'state').get
        let announced = null
        Object.defineProperty(ServiceWorker.prototype, 'state', { get() { return announced ?? state.call(this) } })
        ServiceWorker.prototype.addEventListener = function (type, listener) {
            listen.call(this, type, async (event) => {
                const current = state.call(this)
                while (!navigator.serviceWorker.controller) await new Promise((resolve) => setTimeout(resolve, 50))
                announced = current
                listener(event)
                announced = null
            })
        }
    })
    await firstPage.goto(`http://localhost:${port}/`)
    await firstPage.waitForFunction(() => navigator.serviceWorker.controller !== null, null, { timeout: 30000 })
    await firstPage.getByRole('button', { name: 'New game' }).waitFor({ state: 'attached', timeout: 30000 })
    await firstPage.waitForTimeout(1000)
    if (await firstPage.getByRole('button', { name: 'Reload' }).count()) problems.push('Première visite : nouvelle version annoncée à tort')
    await firstContext.close()
}

// Page demandée pendant la première installation, et reçue juste après : l'activation ne l'a pas vue.
async function checkPageDuringInstall() {
    const installContext = await browser.newContext({ locale: 'en-US' })
    const installPage = await installContext.newPage()
    const controlled = (timeout) => installPage.waitForFunction(() => navigator.serviceWorker.controller !== null, null, { timeout })
        .then(() => true, () => false)
    let release = hold('/?retenue')
    try {
        const installing = installContext.waitForEvent('serviceworker', { timeout: 30000 })
        await installPage.goto(`http://localhost:${port}/`)
        const again = installPage.goto(`http://localhost:${port}/?retenue`)
        const worker = await installing
        const deadline = Date.now() + 30000
        while (!(await worker.evaluate(() => self.registration.active?.state === 'activated'))) {
            if (Date.now() > deadline) throw new Error('installation jamais finie')
            await new Promise((resolve) => setTimeout(resolve, 50))
        }
        release()
        await again
        if (!(await controlled(10000))) problems.push('Page demandée pendant l\'installation : non prise en charge')

        // Rechargement complet (Maj + Recharger) : la page vient du réseau, d'une version pas encore installée.
        release = hold('/offline-files.json')
        newVersion = true
        // Le serveur ne change pas ce fichier, vérifié par son empreinte à l'installation ; la page y lit sa version.
        await installPage.route('**/tableur-plus-web.js*', async (route) => {
            const response = await route.fetch()
            await route.fulfill({ response, body: (await response.text()).replaceAll(version, 'nouvelle') })
        })
        const session = await installContext.newCDPSession(installPage)
        const reloaded = installPage.waitForEvent('load', { timeout: 30000 })
        await session.send('Page.reload', { ignoreCache: true })
        await reloaded
        const site = await installPage.evaluate(() => fetch('styles.css').then((r) => r.headers.get('X-Site')))
        if (site !== 'nouvelle') problems.push(`Rechargement complet non simulé : version « ${site} »`)
        if (await controlled(3000)) problems.push('Rechargement complet : page prise en charge par une autre version')
    } catch (error) {
        problems.push(`Page demandée pendant l'installation : ${error.message}`)
    }
    release()
    newVersion = false
    await installContext.close()
}

// Nouvelle version mise en ligne pendant que l'appli est ouverte. [blocked] : une requête sans réponse retient l'ancienne.
async function checkUpdate(blocked) {
    const label = `Nouvelle version${blocked ? ', ancienne retenue' : ''}`
    const updateContext = await browser.newContext({ locale: 'en-US' })
    const updatePage = await updateContext.newPage()
    const ready = (target) => target.waitForFunction(() => navigator.serviceWorker.controller !== null, null, { timeout: 30000 })
    try {
        await updatePage.goto(`http://localhost:${port}/`)
        await updatePage.evaluate(async () => { await navigator.serviceWorker.ready })
        await ready(updatePage)
        // Autre onglet, avec une saisie en cours : il ne doit pas se recharger.
        const otherPage = await updateContext.newPage()
        await otherPage.goto(`http://localhost:${port}/`)
        await waitForDatabase(otherPage)
        await updatePage.bringToFront()
        if (blocked) await updatePage.evaluate(() => { fetch('sans-reponse').catch(() => {}) })
        newVersion = true
        await updatePage.evaluate(async () => (await navigator.serviceWorker.ready).update())
        const reload = updatePage.getByRole('button', { name: 'Reload' })
        await reload.waitFor({ state: 'attached', timeout: 60000 })
        await updatePage.screenshot({ path: 'smoke-update.png' })
        const reloaded = updatePage.waitForEvent('load', { timeout: 30000 })
        await tap(updatePage, reload)
        await reloaded
        await ready(updatePage)
        if (!(await waitForDatabase(updatePage))) problems.push(`${label} : base absente`)
        const site = await updatePage.evaluate(() => tableurPlusWeb.siteVersion)
        const source = await updatePage.evaluate(async () => (await fetch('styles.css?v=nouvelle')).headers.get('X-Site'))
        if (source !== 'nouvelle') problems.push(`${label} : la page rechargée lit la version « ${source} » (${site})`)
        if (await updatePage.getByRole('button', { name: 'Reload' }).count()) problems.push(`${label} : bandeau encore affiché`)
        const kept = await otherPage.evaluate(async () =>
            (await fetch(`styles.css?v=${tableurPlusWeb.siteVersion}`)).headers.get('X-Site'))
        if (kept !== 'ancienne') problems.push(`${label} : l'autre onglet lit la version « ${kept} »`)
    } catch (error) {
        problems.push(`${label} : ${error.message}`)
    }
    newVersion = false
    await updateContext.close()
}

try {
    await checkSlowNetwork()
    await checkDatabaseError()
    await checkDisplayLost()
    await Promise.all(['papayoo/999', 'papayoo-manche/999', 'papayoo-saisie/999', 'papayoo-modifier/999'].map(checkMissing))
    await Promise.all(['skyjo/999', 'skyjo-saisie/999', 'skyjo-modifier/999', 'serie/999'].map(checkMissing))
    await Promise.all(['compteur/999', 'compteur-saisie/999', 'compteur-modifier/999'].map(checkMissing))
    await Promise.all([checkBackup(), checkFirstVisit(), checkUpdate(false)])
    await checkUpdate(true)
    await checkPageDuringInstall()
    await page.goto(`http://localhost:${port}/`)
    if (!(await page.evaluate(() => crossOriginIsolated))) problems.push('Page non isolée (en-têtes COOP/COEP)')
    if (!(await waitForDatabase())) problems.push('Base tableur-plus.db absente de l\'OPFS')
    console.log(`OPFS : ${(await opfsFiles()).join(', ')}`)
    await page.waitForTimeout(3000)
    await page.screenshot({ path: 'smoke-screenshot.png' })

    await page.reload()
    await page.waitForTimeout(5000)
    if (!(await waitForDatabase())) problems.push('Base tableur-plus.db perdue après rechargement')
    console.log(`Adresse après chargement : ${page.url()}`)

    // Version hors ligne : service worker actif et fichiers en cache.
    const files = Object.keys(JSON.parse(await readFile(join(root, 'offline-files.json'), 'utf8')).files)
    if (!files.includes('index.html') || !files.some((f) => f.endsWith('.wasm')) || !files.some((f) => f.includes('icon_'))) {
        problems.push(`Liste hors ligne incomplète (${files.length} fichiers)`)
    }
    const icons = JSON.parse(await readFile(join(root, 'offline-icons.json'), 'utf8')).files
    const separate = files.filter((f) => f.includes('/icon_') && !icons[f])
    if (separate.length) problems.push(`Icônes absentes de offline-icons.json : ${separate.length}`)
    if ((await readFile(join(root, 'sw.js'), 'utf8')).includes('__TABLEUR_PLUS_VERSION__')) problems.push('sw.js sans version')
    const active = await page.evaluate(async () => {
        const registration = await navigator.serviceWorker.ready
        return registration.active?.state
    })
    console.log(`Service worker : ${active}`)
    const cached = await page.evaluate(async () => {
        const keys = await caches.keys()
        const cache = await caches.open(keys.find((k) => k.startsWith('tableur-plus-')))
        return (await cache.keys()).length
    })
    console.log(`Fichiers en cache : ${cached} / ${files.length}`)
    if (cached < files.length) problems.push(`Cache incomplet : ${cached} / ${files.length}`)

    offline = true
    await context.setOffline(true)
    await page.reload()
    await page.waitForTimeout(5000)
    if (!(await page.evaluate(() => crossOriginIsolated))) problems.push('Hors ligne : page non isolée')
    if (!(await waitForDatabase())) problems.push('Hors ligne : base tableur-plus.db inaccessible')
    await page.screenshot({ path: 'smoke-offline.png' })
} finally {
    await browser.close()
    server.close()
}

if (problems.length) {
    console.error(`\n${problems.length} problème(s) :\n- ${problems.join('\n- ')}`)
    process.exit(1)
}
console.log('\nVersion web : OK')
