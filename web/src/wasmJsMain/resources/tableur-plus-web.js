// Ce que l'appli demande au navigateur en dehors de Compose : reprise après une perte de l'affichage, version hors ligne
// (service worker). Chargé par index.html avant l'appli.
;(function () {
    'use strict'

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

    // --- Hors ligne -------------------------------------------------------------------------------------------
    // Une nouvelle version du site s'installe en arrière-plan et sert à la prochaine ouverture de l'appli.
    if ('serviceWorker' in navigator) {
        window.addEventListener('load', async () => {
            try {
                const registration = await navigator.serviceWorker.register('sw.js')
                // Vérifie la présence d'une nouvelle version à chaque retour sur l'appli.
                document.addEventListener('visibilitychange', () => {
                    if (document.visibilityState === 'visible') registration.update().catch(() => {})
                })
            } catch (error) {
                console.warn('Service worker indisponible', error)
            }
        })
    }
})()
