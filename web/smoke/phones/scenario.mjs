// Scénario joué sur chaque téléphone simulé : une partie de Papayoo, leurs statistiques,
// une partie de Skyjo, une de Skull King, une partie d'un compteur créé sur place, puis redémarrage et perte du réseau.
// Les noms de fonctions du téléphone sont décrits dans screen.mjs.
import { screenOf, sleep } from './screen.mjs'

const DATABASE_EXISTS = `
    const names = []
    for await (const name of (await navigator.storage.getDirectory()).keys()) names.push(name)
    return names.some((n) => n.startsWith('tableur-plus.db'))`

const OFFLINE_READY = `
    const registration = await navigator.serviceWorker.getRegistration()
    return !!registration?.active && !!navigator.serviceWorker.controller`

const OFFLINE_STATE = `
    if (!navigator.serviceWorker) return 'service worker indisponible'
    const registration = await navigator.serviceWorker.getRegistration()
    const files = []
    for (const key of await caches.keys()) files.push(key + ' : ' + (await (await caches.open(key)).keys()).length)
    const states = ['installing', 'waiting', 'active'].map((k) => k + '=' + registration?.[k]?.state)
    return JSON.stringify({ states, controller: !!navigator.serviceWorker.controller, files })`

export async function play(phone, server) {
    const { step, redoAfterReload, see, find, tap, gone, isShown, typePoints, reload } = screenOf(phone)

    const waitUntil = async (code, timeout, failure) => {
        const deadline = Date.now() + timeout
        while (!(await phone.evaluate(code))) {
            if (Date.now() > deadline) throw new Error(await failure())
            await sleep(1000)
        }
    }

    // [again] : la page s'est rechargée ; l'appli a rouvert l'écran et retrouvé les scores déjà tapés.
    async function papayooRound(number, [alice, bruno], again) {
        const start = `Lancer la manche ${number}`
        const scores = 'Manche jouée : saisir les points'
        const next = `Lancer la manche ${number + 1}`
        const shown = again ? (await see(new RegExp(`^(${start}|${scores}|Valider la manche|${next})$`), { role: 'button' })).text : start
        if (shown === next) return // manche déjà enregistrée
        if (shown === start) await tap(start, { role: 'button' })
        if (shown === start || shown === scores) await tap(scores, { role: 'button' })
        const left = again ? parseInt((await see(/^Reste : /)).text.slice('Reste : '.length), 10) : 250
        if (left > 250 - alice) await typePoints('Alice', String(alice))
        if (left > 250 - alice - bruno) await typePoints('Bruno', String(bruno))
        await phone.hideKeyboard?.()
        // Dernier score : proposé par soustraction, à valider d'un appui.
        if (left > 0) {
            if (number === 1) await phone.screenshot('3-papayoo-saisie')
            await tap(`Clara : mettre ${250 - alice - bruno}`, { role: 'button' })
        }
        await see(/^Reste : 0\b/)
        await tap('Valider la manche', { role: 'button' })
        await find(next)
    }

    // Sauvegarde automatique : fichier choisi avec le sélecteur du téléphone, si l'essai sait le piloter ; sinon plus tard.
    async function answerBackup() {
        if (!(await isShown('Sauvegarde automatique', 8000))) return // fichier déjà choisi, ou navigateur qui ne la permet pas
        if (phone.saveBackup) await phone.saveBackup({ tap })
        else await tap('Plus tard', { role: 'button' })
        await gone('Sauvegarde automatique')
    }

    async function finishGame(button, winner) {
        await tap(button)
        await tap('Terminer', { role: 'button' })
        await answerBackup()
        await see(winner)
    }

    await step('L\'appli démarre et la base est prête', async () => {
        await see('Nouvelle partie', { timeout: 60000 })
        await phone.screenshot('1-accueil')
        if (!phone.evaluate) return // appli Android : pas de page web à contrôler
        if (!(await phone.evaluate('return crossOriginIsolated'))) throw new Error('page non isolée (COOP/COEP)')
        // La base se crée juste après le premier affichage.
        await waitUntil(DATABASE_EXISTS, 60000, () => 'base tableur-plus.db absente')
    })

    await step('Messages du premier lancement', async () => {
        // Un seul message à la fois : l'installation, si le navigateur la permet, puis la restauration.
        const first = await see(/^(Installer l’app|Restaurer une sauvegarde \?)$/)
        if (first.text === 'Installer l’app') await tap('Plus tard', { role: 'button' })
        await tap('Commencer sans', { role: 'button' })
        await gone('Restaurer une sauvegarde ?')
    })

    await step('Trois joueurs ajoutés', async () => {
        await tap('Nouvelle partie', { role: 'button' })
        await tap('Choisir les joueurs', { role: 'button' })
        for (const name of ['Alice', 'Bruno', 'Clara']) {
            await tap('Nouveau joueur', { role: 'button' })
            // Le clavier s'ouvre avec la fenêtre et la fait remonter : un appui trop tôt tomberait à côté et la fermerait.
            if (phone.keyboardOpened) await phone.keyboardOpened()
            else await tap('Nom', { role: 'textbox' })
            await phone.type(name)
            await tap('Ajouter', { role: 'button' })
            await gone('Ajouter')
            await see(name)
        }
        await tap('Terminé', { role: 'button' })
        await see('Premier donneur : Clara')
        await phone.screenshot('2-nouvelle-partie')
    })
    if (phone.evaluate) {
        await step('Aucune nouvelle version annoncée à la première visite', async () => {
            if (await isShown('Nouvelle version disponible')) throw new Error('bandeau affiché')
        })
    }
    if (phone.startOnly) return

    await step('Papayoo : partie commencée', async () => {
        await tap('Premier donneur : Alice')
        await tap('Commencer la partie', { role: 'button' })
    })
    await step('Papayoo : une manche saisie au clavier', () => redoAfterReload((again) => papayooRound(1, [100, 90], again)))

    if (phone.evaluate) {
        // Avant tout rechargement : sur iPhone simulé, Safari met jusqu'à 3 min à lancer l'installation, et recharger
        // la page pendant cette attente la bloque pour de bon.
        await step('La version hors ligne est prête', () => waitUntil(OFFLINE_READY, 240000,
            async () => `version hors ligne non installée ${await phone.evaluate(OFFLINE_STATE)}`))
        await step('Recharger la page garde l\'écran ouvert', async () => {
            await reload()
            await see('Lancer la manche 2')
        })
        await step('Une saisie non validée survit au rechargement', async () => {
            await tap('Lancer la manche 2', { role: 'button' })
            await tap('Manche jouée : saisir les points', { role: 'button' })
            await typePoints('Alice', '70')
            await see(/^Reste : 180/)
            await phone.hideKeyboard?.()
            await sleep(3000) // le temps d'enregistrer la frappe
            await reload()
            await see(/^Reste : 180/)
            await redoAfterReload(() => papayooRound(2, [70, 90], true))
        })
    }

    await step('Papayoo : fin de partie et sauvegarde proposée', async () => {
        await finishGame('Terminer la partie', /^Clara a gagné/)
        await phone.screenshot('4-papayoo-fin')
    })
    await step('Statistiques des joueurs de la partie', async () => {
        await tap('Statistiques', { role: 'button' })
        await see('Joueurs de cette partie')
        await find(/^Clara, 1 victoire/)
        await phone.screenshot('5-statistiques')
        await tap('Retour', { role: 'button' })
    })

    await step('« Rejouer » depuis la partie terminée, puis retour à l\'accueil', async () => {
        await tap('Rejouer', { role: 'button' })
        await see('Mêmes réglages')
        await tap('Retour', { role: 'button' })
        await see('Rejouer', { role: 'button' })
        // Page rechargée sur la partie : « Accueil » doit y ramener quand même.
        if (phone.evaluate) await reload()
        await tap('Accueil', { role: 'button' })
        await see('Nouvelle partie', { role: 'button' })
        await phone.screenshot('5-accueil-partie-terminee')
    })
    await step('Skyjo : « Rejouer » depuis l\'accueil, puis changement de jeu', async () => {
        await tap('Rejouer', { role: 'button' })
        await see('Mêmes réglages')
        await tap('Skyjo', { notRole: 'heading' })
        await tap('Choisir les joueurs', { role: 'button' })
        for (const name of ['Alice', 'Bruno', 'Clara']) {
            await tap(`Ajouter ${name} à la table`)
            await gone(`Ajouter ${name} à la table`) // un appui sans effet échoue ici, sans être refait
        }
        await tap('Terminé', { role: 'button' })
        await tap('Commencer la partie', { role: 'button' })
    })
    await step('Skyjo : une manche saisie au clavier', () => redoAfterReload(async (again) => {
        const start = 'Saisir la manche 1'
        const next = 'Saisir la manche 2'
        const shown = again ? (await see(new RegExp(`^(${start}|Valider la manche|${next})$`), { role: 'button' })).text : start
        if (shown === next) return // manche déjà enregistrée
        if (shown === start) await tap(start, { role: 'button' })
        await tap('Fermé par : Clara')
        for (const [name, points] of [['Alice', '20'], ['Bruno', '12'], ['Clara', '4']]) await typePoints(name, points)
        await phone.hideKeyboard?.()
        await phone.screenshot('6-skyjo-saisie')
        await tap('Valider la manche', { role: 'button' })
        await find(next)
    }))
    await step('Skyjo : fin de partie', async () => {
        await finishGame('Terminer la partie', /^Clara a gagné/)
        await phone.screenshot('7-skyjo-fin')
    })

    await step('Skull King : partie commencée', async () => {
        await tap('Accueil', { role: 'button' })
        await tap('Nouvelle partie', { role: 'button' })
        await tap('Skull King', { notRole: 'heading' })
        await tap('Choisir les joueurs', { role: 'button' })
        for (const name of ['Alice', 'Bruno', 'Clara']) {
            await tap(`Ajouter ${name} à la table`)
            await gone(`Ajouter ${name} à la table`)
        }
        await tap('Terminé', { role: 'button' })
        await tap('Premier donneur : Alice')
        await see('Alice distribue, Bruno commence')
        await phone.screenshot('8-skull-king-pret')
        await tap('Commencer la partie', { role: 'button' })
    })
    await step('Skull King : une manche, des mises aux plis', () => redoAfterReload(async (again) => {
        const start = 'Lancer la manche 1'
        const next = 'Lancer la manche 2'
        const bidsDone = 'Manche jouée : saisir les plis'
        const shown = again
            ? (await see(new RegExp(`^(${start}|${bidsDone}|Valider la manche|${next})$`), { role: 'button' })).text
            : start
        if (shown === next) return // manche déjà enregistrée
        if (shown === start) await tap(start, { role: 'button' })
        if (shown !== 'Valider la manche') {
            for (const [name, bid] of [['Alice', '0'], ['Bruno', '1'], ['Clara', '1']]) await typePoints(`Mise de ${name}`, bid)
            await phone.hideKeyboard?.()
            await phone.screenshot('8-skull-king-mises')
            await tap(bidsDone, { role: 'button' })
        }
        await typePoints('Plis de Alice', '0')
        await typePoints('Plis de Bruno', '1')
        // La case du bonus apparaît sous Bruno et décale Clara : l'attendre avant de toucher plus bas.
        await see('Bonus de Bruno')
        await typePoints('Bonus de Bruno', '10')
        await typePoints('Plis de Clara', '0')
        await phone.hideKeyboard?.()
        await phone.screenshot('8-skull-king-plis')
        await tap('Valider la manche', { role: 'button' })
        await find(next)
        await see('−10') // mise de Clara, ratée d'un pli
    }))
    await step('Skull King : fin de partie', async () => {
        await finishGame('Terminer la partie', /^Bruno a gagné/)
        await phone.screenshot('8-skull-king-fin')
    })

    await step('Compteur : créé depuis « Nouvelle partie »', async () => {
        await tap('Accueil', { role: 'button' })
        await tap('Nouvelle partie', { role: 'button' })
        await tap('Compteurs', { notRole: 'heading' })
        await tap('Créer un compteur', { role: 'button' })
        await tap('Nom', { role: 'textbox' })
        await phone.type('Belote')
        await phone.hideKeyboard?.()
        await phone.screenshot('8-compteur-nouveau')
        await tap('Créer', { role: 'button' })
        await gone('Créer')
        await see('Belote')
        await tap('Choisir les joueurs', { role: 'button' })
        for (const name of ['Alice', 'Bruno', 'Clara']) {
            await tap(`Ajouter ${name} à la table`)
            await gone(`Ajouter ${name} à la table`)
        }
        await tap('Terminé', { role: 'button' })
        await phone.screenshot('8-compteur-pret')
        await tap('Commencer la partie', { role: 'button' })
    })
    await step('Compteur : une manche avec un score négatif', () => redoAfterReload(async (again) => {
        const start = 'Saisir la manche 1'
        const next = 'Saisir la manche 2'
        const shown = again ? (await see(new RegExp(`^(${start}|Valider la manche|${next})$`), { role: 'button' })).text : start
        if (shown === next) return // manche déjà enregistrée
        if (shown === start) await tap(start, { role: 'button' })
        // Beaucoup de claviers de téléphone n'ont pas de signe moins : la touche « − » l'écrit dans une case vide.
        if (!again) await tap('Retirer 1 au score de Alice', { role: 'button' })
        for (const [name, points] of [['Alice', '20'], ['Bruno', '162'], ['Clara', '90']]) await typePoints(name, points)
        await phone.hideKeyboard?.()
        await phone.screenshot('8-compteur-saisie')
        await tap('Valider la manche', { role: 'button' })
        await find(next)
        await see('−20')
    }))
    await step('Compteur : fin de partie', async () => {
        await finishGame('Terminer la partie', /^Bruno a gagné/)
        await phone.screenshot('8-compteur-fin')
    })

    const gamesAreKept = async () => {
        await tap('Historique')
        for (const game of ['Papayoo', 'Skyjo', 'Skull King', 'Belote']) await find(game, { role: 'button' })
    }
    await step('Les quatre parties sont toujours là après un redémarrage', async () => {
        await phone.open()
        await gamesAreKept()
        await phone.screenshot('9-historique')
    })

    if (!phone.evaluate) return
    await step('L\'appli marche sans réseau', async () => {
        await server.stop()
        await phone.open()
        await gamesAreKept()
        await phone.screenshot('10-hors-ligne')
    })
}
