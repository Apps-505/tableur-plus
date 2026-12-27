// Pont entre l'appli (Kotlin/Wasm) et les API du navigateur : fichiers de sauvegarde, partage, installation
// sur l'écran d'accueil, mise à jour hors ligne (service worker), protection du stockage et reprise après une perte
// de l'affichage.
// Les fonctions asynchrones renvoient des promesses, attendues côté Kotlin (voir TableurPlusWebApi.kt).
;(function () {
    'use strict'

    // --- Fichiers ---------------------------------------------------------------------------------------------
    // Les fichiers choisis restent côté JavaScript ; l'appli ne manipule que leur adresse :
    //   mem:N       fichier ou poignée choisi pendant la session
    //   download:N  téléchargement du nom N
    //   idb:auto    fichier de la sauvegarde automatique (poignée gardée dans IndexedDB)
    const registry = new Map()
    let nextId = 1
    const register = (value) => {
        const id = 'mem:' + nextId++
        registry.set(id, value)
        return id
    }

    const DB = 'tableur-plus-files'
    const STORE = 'handles'
    function idb(mode, action) {
        return new Promise((resolve, reject) => {
            const open = indexedDB.open(DB, 1)
            open.onupgradeneeded = () => open.result.createObjectStore(STORE)
            open.onerror = () => reject(open.error)
            open.onsuccess = () => {
                const request = action(open.result.transaction(STORE, mode).objectStore(STORE))
                request.onsuccess = () => resolve(request.result)
                request.onerror = () => reject(request.error)
            }
        })
    }

    const jsonType = { description: 'Sauvegarde Sans rancune', accept: { 'application/json': ['.json'] } }
    const canPickSave = () => typeof window.showSaveFilePicker === 'function'

    async function pickSave(name) {
        try {
            return await window.showSaveFilePicker({ suggestedName: name, types: [jsonType] })
        } catch (error) {
            if (error && error.name === 'AbortError') return null
            throw error
        }
    }

    function download(text, name) {
        const url = URL.createObjectURL(new Blob([text], { type: 'application/json' }))
        const link = document.createElement('a')
        link.href = url
        link.download = name
        document.body.appendChild(link)
        link.click()
        link.remove()
        setTimeout(() => URL.revokeObjectURL(url), 60000)
    }

    // --- Affichage --------------------------------------------------------------------------------------------
    // Le navigateur peut couper l'affichage graphique d'une page (mémoire insuffisante, retour d'arrière-plan,
    // surtout sur iPhone). Compose ne le rétablit pas : l'écran resterait blanc. On recharge la page, qui rouvre le
    // même écran, une fois l'appli visible et au plus toutes les 10 s, pour ne pas recharger en boucle. Le délai de
    // trois secondes laisse un appareil lent finir l'action en cours (créer une partie) et mettre l'adresse à jour.
    const RELOAD_KEY = 'tableur-plus-affichage-perdu'
    let displayLost = false
    function onDisplayLost(event) {
        if (displayLost || !event.target.isConnected) return
        displayLost = true
        const wait = Math.max(3000, Number(sessionStorage.getItem(RELOAD_KEY) ?? 0) + 10000 - Date.now())
        const reload = () => {
            if (document.visibilityState !== 'visible') return
            document.removeEventListener('visibilitychange', reload)
            sessionStorage.setItem(RELOAD_KEY, String(Date.now()))
            location.reload()
        }
        setTimeout(() => {
            document.addEventListener('visibilitychange', reload)
            reload()
        }, wait)
    }
    // Le canevas est créé par Compose dans un arbre isolé (shadow DOM), d'où l'événement ne sort pas.
    const getContext = HTMLCanvasElement.prototype.getContext
    HTMLCanvasElement.prototype.getContext = function (type, ...options) {
        if (type.startsWith('webgl')) this.addEventListener('webglcontextlost', onDisplayLost)
        return getContext.call(this, type, ...options)
    }

    // --- Installation -----------------------------------------------------------------------------------------
    let installPrompt = null
    let installWaiters = []
    const notifyInstall = () => {
        const waiters = installWaiters
        installWaiters = []
        waiters.forEach((resolve) => resolve(installOption()))
    }
    window.addEventListener('beforeinstallprompt', (event) => {
        event.preventDefault()
        installPrompt = event
        notifyInstall()
    })
    window.addEventListener('appinstalled', () => {
        installPrompt = null
        notifyInstall()
    })
    const standalone = () => window.matchMedia('(display-mode: standalone)').matches || navigator.standalone === true
    const ios = () => /iPhone|iPad|iPod/.test(navigator.userAgent) ||
        (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1)
    function installOption() {
        if (standalone()) return 'none'
        if (installPrompt) return 'prompt'
        if (ios()) return 'ios'
        return 'none'
    }

    // --- Mise à jour (service worker) -------------------------------------------------------------------------
    let updateReady = false
    let applying = false
    let reloading = false
    let updateWaiters = []
    let registration = null
    const reloadOnce = () => {
        if (reloading) return
        reloading = true
        location.reload()
    }
    const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
    const markUpdate = () => {
        updateReady = true
        updateWaiters.forEach((resolve) => resolve(true))
        updateWaiters = []
    }
    if ('serviceWorker' in navigator) {
        window.addEventListener('load', async () => {
            try {
                registration = await navigator.serviceWorker.register('sw.js')
                // Page demandée pendant la première installation (rechargement, second onglet) et arrivée juste après :
                // la prise en charge faite à l'activation l'a manquée, et rien ne la referait avant un rechargement.
                navigator.serviceWorker.ready.then(({ active }) => {
                    if (!navigator.serviceWorker.controller) active.postMessage('claim-__TABLEUR_PLUS_VERSION__')
                })
                const watch = (worker) => worker && worker.addEventListener('statechange', () => {
                    if (worker.state === 'installed' && navigator.serviceWorker.controller) markUpdate()
                })
                if (registration.waiting && navigator.serviceWorker.controller) markUpdate()
                registration.addEventListener('updatefound', () => {
                    // Première visite : rien à remplacer. Le savoir dès maintenant, car Safari peut annoncer
                    // « installed » une fois que cette première version a déjà pris la main.
                    if (registration.active) watch(registration.installing)
                })
                // Vérifie la présence d'une nouvelle version à chaque retour sur l'appli.
                document.addEventListener('visibilitychange', () => {
                    if (document.visibilityState === 'visible') registration.update().catch(() => {})
                })
            } catch (error) {
                console.warn('Service worker indisponible', error)
            }
        })
        navigator.serviceWorker.addEventListener('controllerchange', () => {
            // Seul l'onglet où « Recharger » a été touché : un autre peut avoir une saisie en cours.
            if (applying) reloadOnce()
        })
    }

    window.tableurPlusWeb = {
        /** Empreinte de la version du site qui a servi cette page. */
        siteVersion: '__TABLEUR_PLUS_VERSION__',

        canAutoSave: () => canPickSave(),

        /** Adresse où exporter : fichier choisi (Chrome, Edge) ou téléchargement ; null si annulé. */
        async pickExport(name) {
            if (!canPickSave()) return 'download:' + name
            const handle = await pickSave(name)
            return handle ? register(handle) : null
        },

        /** Fichier de la sauvegarde automatique, gardé pour les prochaines sessions ; null si annulé. */
        async pickAuto(name) {
            const handle = await pickSave(name)
            if (!handle) return null
            await idb('readwrite', (store) => store.put(handle, 'auto'))
            return 'idb:auto'
        },

        /** Fichier à importer ; null si annulé. */
        pickImport() {
            return new Promise((resolve) => {
                const input = document.createElement('input')
                input.type = 'file'
                input.accept = '.json,application/json'
                input.addEventListener('change', () => resolve(input.files[0] ? register(input.files[0]) : null))
                input.addEventListener('cancel', () => resolve(null))
                input.click()
            })
        },

        /** Écrit le texte : « ok », « permission » (autorisation à redemander) ou « missing » (fichier oublié). */
        async write(id, text) {
            if (id.startsWith('download:')) {
                download(text, id.substring('download:'.length))
                return 'ok'
            }
            const handle = id === 'idb:auto' ? await idb('readonly', (store) => store.get('auto')) : registry.get(id)
            if (!handle) return 'missing'
            if (handle.queryPermission && (await handle.queryPermission({ mode: 'readwrite' })) !== 'granted') {
                return 'permission'
            }
            const writable = await handle.createWritable()
            await writable.write(text)
            await writable.close()
            return 'ok'
        },

        /** Redemande l'autorisation d'écrire dans le fichier automatique (juste après un appui). */
        async requestAutoPermission() {
            const handle = await idb('readonly', (store) => store.get('auto'))
            if (!handle) return false
            return (await handle.requestPermission({ mode: 'readwrite' })) === 'granted'
        },

        /** Contenu du fichier choisi à l'import ; null s'il est inconnu. */
        async read(id) {
            const file = registry.get(id)
            registry.delete(id)
            return file ? await file.text() : null
        },

        /** Nom du fichier de la sauvegarde automatique ; null s'il est inconnu. */
        async fileName(id) {
            const handle = id === 'idb:auto' ? await idb('readonly', (store) => store.get('auto')) : registry.get(id)
            return handle ? handle.name : null
        },

        /** Prépare une copie à partager et renvoie son adresse. */
        shareable(text, name) {
            return register(new File([text], name, { type: 'application/json' }))
        },

        /** Menu de partage du téléphone si le navigateur sait partager un fichier, sinon téléchargement. */
        async share(id, title) {
            const file = registry.get(id)
            registry.delete(id)
            if (!file) return
            if (navigator.canShare && navigator.canShare({ files: [file] })) {
                try {
                    await navigator.share({ files: [file], title })
                } catch (error) {
                    // Partage annulé : rien à faire.
                }
            } else {
                download(await file.text(), file.name)
            }
        },

        installOption: () => installOption(),
        /** Se résout au prochain changement de l'option d'installation. */
        nextInstallOption: () => new Promise((resolve) => installWaiters.push(resolve)),
        async install() {
            if (!installPrompt) return
            const prompt = installPrompt
            installPrompt = null
            await prompt.prompt()
            notifyInstall()
        },

        /** Se résout quand une nouvelle version est prête (immédiatement si elle l'est déjà). */
        waitForUpdate: () => (updateReady ? Promise.resolve(true) : new Promise((resolve) => updateWaiters.push(resolve))),
        async applyUpdate() {
            if (applying) return
            applying = true
            if (!registration || !registration.waiting) return reloadOnce()
            registration.waiting.postMessage('skipWaiting')
            // D'ordinaire, la nouvelle version prend la main aussitôt (controllerchange). Mais l'ancienne peut être
            // retenue par une requête sans réponse : on s'en détache alors, et la page revient du réseau.
            await wait(2000)
            if (reloading) return
            try {
                const answer = await fetch('sw.js', { cache: 'no-store', signal: AbortSignal.timeout(5000) })
                if (answer.ok && !reloading) await registration.unregister()
            } catch (error) {
                // Sans réseau : la page se recharge dans sa version actuelle.
            }
            reloadOnce()
        },

        /** Protection du stockage : « yes », « no », ou « na » si le navigateur ne la gère pas. */
        async persist() {
            if (!navigator.storage || !navigator.storage.persist) return 'na'
            try {
                if (await navigator.storage.persisted()) return 'yes'
                return (await navigator.storage.persist()) ? 'yes' : 'no'
            } catch (error) {
                return 'no'
            }
        },

        /** Messages montrés une seule fois ; sans stockage local (navigation privée), ils reviennent. */
        answered(notice) {
            try {
                return localStorage.getItem('tableur-plus-vu-' + notice) !== null
            } catch (error) {
                return false
            }
        },
        answer(notice) {
            try {
                localStorage.setItem('tableur-plus-vu-' + notice, '1')
            } catch (error) {
                // Le message reviendra à la prochaine ouverture.
            }
        },
    }
})()
