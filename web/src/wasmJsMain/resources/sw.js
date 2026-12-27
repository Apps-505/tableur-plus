// Service worker : version hors ligne du site. Tous les fichiers listés dans offline-files.json sont mis en cache
// à l'installation ; ensuite, le site est servi depuis le cache, réseau en secours.
// VERSION est remplacée au build par une empreinte des fichiers : elle change à chaque nouvelle version du site,
// ce qui déclenche l'installation de la nouvelle version. Elle sert une fois tous les onglets de
// l'appli fermés, ou dès que « Recharger » est touché (message skipWaiting).
const VERSION = '__TABLEUR_PLUS_VERSION__'
const CACHE = 'tableur-plus-' + VERSION

self.addEventListener('install', (event) => {
    event.waitUntil((async () => {
        // Juste après une mise en ligne, le serveur peut mélanger deux versions : l'installation échoue alors, et le
        // navigateur la retentera.
        const read = async (file) => {
            const content = await (await fetch(file, { cache: 'no-store' })).json()
            if (content.version !== VERSION) throw new Error(`${file} : autre version du site`)
            return content.files
        }
        const load = async (file, integrity) => {
            const response = await fetch(file, { cache: 'reload', ...(integrity && { integrity }) })
            if (!response.ok) throw new Error(`${file} : ${response.status}`)
            await cache.put(file, response)
        }
        const [files, icons] = await Promise.all([read('offline-files.json'), read('offline-icons.json')])
        const cache = await caches.open(CACHE)
        // Les images sont réunies dans offline-icons.json ; chacune garde sa propre adresse dans le cache.
        await Promise.all([
            ...Object.entries(files).filter(([file]) => !(file in icons)).map(([file, hash]) => load(file, hash)),
            ...Object.entries(icons).map(([file, content]) =>
                cache.put(file, new Response(content, { headers: { 'Content-Type': 'application/xml' } }))),
        ])
    })())
})

self.addEventListener('message', (event) => {
    if (event.data === 'skipWaiting') self.skipWaiting()
    // Page non prise en charge (voir tableur-plus-web.js). Une page d'une autre version y lirait des fichiers qui ne sont
    // pas les siens : elle attend sa propre version.
    if (event.data === 'claim-' + VERSION) event.waitUntil(self.clients.claim())
})

self.addEventListener('activate', (event) => {
    event.waitUntil((async () => {
        // La version précédente est gardée : une page encore ouverte continue d'y lire ses fichiers.
        const old = (await caches.keys()).filter((key) => key.startsWith('tableur-plus-') && key !== CACHE)
        for (const key of old.slice(0, -1)) await caches.delete(key)
        await self.clients.claim()
    })())
})

self.addEventListener('fetch', (event) => {
    const request = event.request
    const url = new URL(request.url)
    if (request.method !== 'GET' || url.origin !== self.location.origin) return
    event.respondWith((async () => {
        // Les textes sont lus par position dans leur fichier : celui d'une autre version les rendrait illisibles.
        // La page demande donc sa propre version (?v=), même si une nouvelle a pris la main entre-temps.
        const own = 'tableur-plus-' + url.searchParams.get('v')
        const cache = await caches.open(await caches.has(own) ? own : CACHE)
        const cached = await cache.match(request, { ignoreSearch: true }) ||
            (request.mode === 'navigate' ? await cache.match('index.html') : undefined)
        // Une requête sans réponse empêcherait la nouvelle version de prendre la main.
        if (!cached) return fetch(request, { signal: AbortSignal.timeout(30000) })
        // Réponse recopiée : sans adresse propre, elle garde celle de la requête. Indispensable pour les workers
        // de SQLite, qui lisent leurs paramètres dans leur adresse (?vfs=opfs) alors que le cache l'ignore.
        return new Response(cached.body, { status: cached.status, statusText: cached.statusText, headers: cached.headers })
    })())
})
