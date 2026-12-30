# Architecture

Kotlin Multiplatform et Compose Multiplatform, comme papayo-reloaded et skyjobar. Décisions : [ADR](adr/README.md). Ajouter un jeu, une variante, un succès ou une donnée : [AJOUTER.md](AJOUTER.md).

## Modules

| Module | Contenu | Dépend de |
|---|---|---|
| `domain` | Règles des noms de joueurs, types de jeux, partie de n'importe quel jeu (`games`), un paquet par jeu (`papayoo`, `skyjo`, `counter`, `skullking`) avec ses règles, et les interfaces des dépôts (`repository`, `settings`, `backup`). Kotlin pur | rien |
| `shared` | Base Room, dépôts, ViewModels, écrans, thème, textes, icônes | `domain` |
| `app` | Point d'entrée Android, base sur Android, tests d'écran et tests sur émulateur | `shared` |
| `web` | Point d'entrée du navigateur, base sur le web, page et fichiers du site | `shared` |

## Couches

Écran Compose → ViewModel → dépôt (interface) → DAO Room. Les ViewModels ne connaissent que des interfaces ; celles des dépôts sont dans `domain`, leur mise en œuvre (`Default…`) dans `data`, qu'un écran n'importe jamais (contrôlé par la CI, `verifier-robustesse`). Koin assemble le tout (`di/`, et `data/di/` pour ce qui est propre à Android).

### Lecture commune des parties

Décision : [ADR 0009](adr/0009-lecture-commune.md). `AllGamesRepository` réunit les parties de tous les jeux ; les écrans communs (accueil, historique, séries, joueurs, statistiques, sauvegarde, choix du jeu) ne les lisent que là. Chaque partie y est un `SavedGame` (`domain/games`) : ce que tous les jeux ont en commun, et la partie du jeu. Les écrans d'un jeu gardent le dépôt de leur jeu ; l'historique aussi, seulement pour copier une partie.

`PlayedGame` (`domain/model`) dit quelles parties sont comparables : le type de jeu et, pour un type qui en réunit plusieurs, lequel. Séries, classement et succès « Touche-à-tout » s'en servent, jamais de `GameType` seul.

Un `when` sur `GameType`, `PlayableGame`, `ShownGame`, `SavedGame` ou un type par jeu (`GameSettingsUi`, `GameStatsUi`) n'a jamais de `else` : c'est ce qui empêche de compiler avec un jeu oublié.

## Navigation

`shared/ui/navigation` : une destination par écran, et une barre du bas (`BottomBar`) sur les écrans de premier niveau (`TopLevel`). Les noms de série des destinations servent d'adresses à la version web.

## Écrans des jeux

- `feature/home` et `feature/newgame` : communs à tous les jeux. `PlayableGame` liste les jeux qui ont leurs écrans ; `ShownGame` est le jeu qu'une partie affiche (nom, icône, statistiques), le même pour les jeux qui ont leurs écrans, et un `ShownCounter` pour chaque compteur ([ADR 0016](adr/0016-jeu-affiche.md)).
- `feature/history` : l'historique de tous les jeux. `feature/gamelist` : ce que l'accueil et l'historique ont en commun. `GameSummary` résume une partie quel que soit le jeu ; un nouveau jeu y ajoute sa conversion et ses réglages (`GameSettingsUi`), exigés par le compilateur.
- Variantes ([ADR 0014](adr/0014-catalogue-des-variantes.md)) : un catalogue par jeu dans `domain` (`PapayooVariant`, `SkyjoVariant`, `SkullKingVariant`) dit lesquelles sont actives et dans quel ordre les afficher ; `shared` leur donne un nom et une description. L'ordre du calcul est dans le moteur du jeu.
- `feature/stats` : statistiques d'un joueur, et comparaison des joueurs d'une partie. Les calculs sont dans `domain` : `PapayooPlayerStats`, `SkyjoPlayerStats`, `SkullKingPlayerStats` et `CounterPlayerStats` choisissent ce qui compte dans leur jeu, `domain/stats` fait les moyennes et les décomptes communs.
- `feature/ranking` : classement de tous les joueurs, et la carte qui l'ouvre dans l'onglet Joueurs. `PlayerRanking` (`domain/stats`) le calcule à partir de ce que `SavedGame` a de commun (fin et places) : un nouveau jeu y entre sans rien ajouter.
- `feature/achievements` : succès d'un joueur (carte, page, volet) et succès obtenus à une partie. `domain/achievements` les calcule à partir des `SavedGame` ([ADR 0012](adr/0012-succes.md)) : `GameCourse` donne le déroulement d'une partie quel que soit le jeu, `PapayooAchievements`, `SkyjoAchievements` et `SkullKingAchievements` les succès propres à leur jeu. Un nouveau jeu y ajoute les siens, exigés par le compilateur.
- `feature/game`, `feature/setup` et `feature/editgame` : morceaux d'écran communs, sans règle de jeu (en-tête, correction et suppression de la dernière manche, cadre du rappel des règles, classement, graphe, tableau des manches, joueurs à table, cadre de « Modifier la partie »).
- `feature/papayoo`, `feature/skyjo` et `feature/skullking` : un paquet par jeu, avec `newgame`, `setup` (réglages), `game`, `round` et `editgame` (sauf au Skull King, dont les parties ne se modifient pas). Un jeu n'utilise jamais le paquet de l'autre.
- `feature/counter` : compteurs : `newgame` (choix du compteur et de la partie), `form` (créer, modifier, supprimer un compteur), `setup` (fin de partie), `round` (saisie d'une manche), `game` (partie et nouvelle fin), `editgame` (changer la fin).
- Code propre à un jeu, dans tous les modules : il porte le nom du jeu (`PapayooGameScreen`, `skyjoChangeText`), selon la règle commune « Découpage et noms » (`regles/code.md`, § 4), contrôlée par la CI.
- Le contenu de chaque volet est séparé de sa fenêtre, pour être capturé par les tests d'écran.
- Boutons : toujours ceux de `ui/components/Buttons.kt` (ADR [0003](adr/0003-boutons-communs.md) et [0011](adr/0011-rejouer.md)).
- Choix : couleurs de `ui/components/ChoiceColors.kt` ; un joueur se désigne avec `ui/components/PlayerTile.kt` ([REGLES.md](REGLES.md), « Choix »).

## Sauvegarde

Décision et format : ADR [0004](adr/0004-sauvegarde-json.md) et [0010](adr/0010-version-sauvegarde.md). Règles : [REGLES.md](REGLES.md), § 8.

| Élément | Rôle |
|---|---|
| `data/backup/BackupMapper` | Écrit le fichier ; le lit et le vérifie en entier |
| `PapayooBackupMapper`, `SkyjoBackupMapper`, `CounterBackupMapper`, `SkullKingBackupMapper` | Partie d'un jeu ↔ fichier |
| `CounterImport` | Compteurs du fichier, retrouvés dans la base ou ajoutés |
| `BackupRepository` | Export, vérification (`CheckedBackup`), et import en une transaction |
| `BackupExporter` | Fait une sauvegarde et note sa date |
| `BackupFileStore` | Accès aux fichiers, propre à la plateforme (`AndroidBackupFiles`) |
| `rememberBackupLaunchers` | Fenêtres de la plateforme : choix d'un fichier, partage |
| `EndOfGameBackupHost` | Sauvegarde de fin de partie, présente sur tous les écrans |

- Android vide un document avant de l'écrire. `AndroidBackupFiles` garde donc d'abord la nouvelle sauvegarde dans l'appli (`PendingBackup`) : écriture refusée, la précédente est remise ; appli arrêtée au milieu, `MainActivity` termine l'écriture au démarrage suivant. Sur le web, le navigateur ne remplace le fichier qu'une fois l'écriture finie.
- La fin de partie est détectée en observant les parties, une fois la manche enregistrée. Un import ne la déclenche pas.
- `PapayooGameWriter`, `SkyjoGameWriter`, `CounterGameWriter` et `SkullKingGameWriter` écrivent une partie complète ; la création, la copie et l'import passent par eux.
- Un nouveau jeu ajoute sa liste au fichier, son convertisseur, et incrémente la version du format. La lecture de la base et du fichier, l'écriture et l'import passent par `SavedGame` : un jeu oublié ne compile pas. La version du format, elle, reste à changer à la main.

## Base de données

Une seule base, `tableur-plus.db`.

| Table | Contenu |
|---|---|
| `players` | Joueurs, communs à tous les jeux. Unicité sur `name_key`, le nom en minuscules calculé par `PlayerNames` |
| `games` | Parties de tous les jeux : `type`, dates, fin, partie d'origine d'une copie |
| `game_players` | Places autour de la table |
| `rounds` | Manches : numéro, reprise ou non d'une partie d'origine |
| `setup_changes`, `setup_change_players` | Changements en cours de partie et joueurs présents ensuite |
| `series`, `series_games` | Séries de parties d'un jeu, ou d'un compteur, et leurs parties ([ADR 0005](adr/0005-series.md)) |
| `app_settings` | Réglages de l'appli, une seule ligne : thème, fichier et dates de sauvegarde |

Ce qui est propre à un jeu est dans des tables à son nom, qui complètent `games`, `rounds` et `setup_changes`. Papayoo :

| Table | Contenu |
|---|---|
| `papayoo_games` | Cible, variantes, premier donneur, sens ; couleur et mode de la saisie en cours |
| `papayoo_rounds`, `papayoo_scores` | Cible de la manche, couleur, qui a joué et ramassé le Papayoo, qui a ramassé le Payoo 1 ; points des plis et paris |
| `papayoo_setup_changes` | Réglages après un changement en cours de partie |
| `papayoo_draft_bets`, `papayoo_draft_scores` | Saisie de la manche en cours, pas encore validée |

Skyjo :

| Table | Contenu |
|---|---|
| `skyjo_games` | Fin de partie, variantes ; joueur qui a fermé dans la saisie en cours |
| `skyjo_rounds`, `skyjo_scores` | Joueur qui a fermé ; score des cartes de chacun, avant bonus ou doublement |
| `skyjo_setup_changes` | Réglages après un changement en cours de partie |
| `skyjo_used_kits` | Kits de secours utilisés pendant la manche en cours |
| `skyjo_draft_scores` | Scores de la manche en cours, pas encore validés |

Compteurs ([ADR 0017](adr/0017-base-des-compteurs.md)) :

| Table | Contenu |
|---|---|
| `counters` | Compteurs créés par l'utilisateur : nom unique (`name_key`), icône, sens du score, fin proposée |
| `counter_games` | Compteur d'une partie, et sa fin à la création |
| `counter_scores` | Points de chacun à une manche |
| `counter_setup_changes` | Fin après un changement en cours de partie |
| `counter_draft_scores` | Points de la manche en cours, pas encore validés |

Skull King :

| Table | Contenu |
|---|---|
| `skull_king_games` | Premier donneur, manches prévues (départages compris), variantes ; mises faites et plis perdus dans la saisie en cours |
| `skull_king_rounds`, `skull_king_scores` | Cartes distribuées, plis perdus ; mise, plis et bonus de chacun |
| `skull_king_draft_scores` | Mise, plis et bonus de la manche en cours, pas encore validés |

Une partie de Skull King ne change pas en cours de route : pas de table de changements.

Le dépôt d'un jeu (`PapayooRepository`, `SkyjoRepository`, `CounterRepository`, `SkullKingRepository`) écrit les deux familles de tables en une seule transaction. Les réglages proposés à « Nouvelle partie » se déduisent des parties enregistrées (`PapayooNewGameSettings`, `SkyjoNewGameSettings`, `SkullKingNewGameSettings`) : aucune table ne les garde.

- Supprimer une partie supprime ses manches et ses changements, jamais ses joueurs ; ses copies restent. `GameRepository.deleteGame`, commun aux jeux, donne d'abord les manches de la partie à sa plus ancienne copie (`inherited` passe à faux), pour les garder dans les statistiques.
- Un joueur assis à une table, au départ ou après un changement, ne peut pas être supprimé de la base.

### Versions du schéma

| Version | Contenu |
|---|---|
| 1 | Tables communes |
| 2 | Tables du Papayoo |
| 3 | Tables du Skyjo |
| 4 | Réglages de la sauvegarde dans `app_settings` |
| 5 | Variante « Moi d'abord » du Skyjo (`me_first`), désactivée dans les parties déjà enregistrées |
| 6 | Tables des séries |
| 7 | Variante « Vengeance » du Papayoo : ses points et qui a joué le Papayoo ; désactivée dans les parties déjà enregistrées |
| 8 | Tables des compteurs ; compteur d'une série (`counter_id`), 0 pour les séries déjà enregistrées |
| 9 | Tables du Skull King |

## Séries

Règles : [REGLES.md](REGLES.md), § 9. `SeriesStandings` (`domain/series`) calcule le cumul à partir de parties résumées, quel que soit le jeu ; `SeriesRepository` range les parties et supprime une série vide. `feature/series` contient l'écran d'une série, le choix des séries (`SeriesPicker`, `SeriesPanel`, communs à « Nouvelle partie » et à l'historique) et les liens d'une partie vers ses séries. `NewGameSeries` décide des séries cochées au départ. Un nouveau jeu ajoute la ligne « Série » à sa « Nouvelle partie ».

## Version web

Module `web`, repris de skyjobar et de papayo-reloaded : [ADR 0006](adr/0006-version-web.md).

- **Démarrage** (`Main.kt`) : police de symboles, puis `DatabaseGate` ouvre la base avant l'appli, ou affiche `DatabaseErrorScreen`.
- **Base** : même Room que sur Android, avec SQLite en WebAssembly dans un worker (`web/worker`), enregistrée dans le stockage privé du site (OPFS). Le site doit être servi avec les en-têtes de `_headers`, sinon la base ne s'ouvre pas.
- **Polices** : le navigateur ne fournit pas de police de secours à Compose. `symbols.ttf`, extraite de Noto Sans Math, contient ♠ ♦ ♣ ; un nouveau signe absent d'Inter et de Space Grotesk doit y être ajouté, sinon il s'affiche en carré vide.
- **Affichage coupé par le navigateur**, surtout sur iPhone : Compose ne le rétablit pas et l'écran resterait blanc. `tableur-plus-web.js` recharge la page après 3 secondes, le temps de finir l'action en cours.
- **Safari 27.2** : un défaut de ce navigateur fausse les mesures de texte (écran vide, plantage à « Nouveau joueur »). `web/webpack/skiko-sans-appel-terminal.js` protège les appels à Skiko à l'assemblage du site. À retirer quand Safari 27.2 ne sera plus utilisé.
- **Hors ligne** : `sw.js` met tout le site en cache ; `offline-files.json` et `offline-icons.json` sont produits à la compilation. Une nouvelle version sert une fois tous les onglets de l'appli fermés, ou dès que « Recharger » est touché. Chaque fichier est vérifié par son empreinte à l'installation : deux versions ne peuvent pas se mélanger. Une page demandée pendant la première installation peut échapper à la prise en charge (`clients.claim()`) : elle la redemande, et `sw.js` n'accepte qu'une page de sa version.
- **Une page, une version** : la page demande ses fichiers avec `?v=<empreinte>` et `sw.js` garde le cache de la version précédente. Compose lit les textes par position dans leur fichier : avec celui d'une autre version, ils seraient illisibles. Si une requête sans réponse retient l'ancienne version, « Recharger » s'en détache après 2 secondes (`applyUpdate`).
- **Pont avec le navigateur** : `tableur-plus-web.js` (objet `tableurPlusWeb`), déclaré en Kotlin dans `TableurPlusWebApi.kt`. Toute fonction ajoutée d'un côté l'est de l'autre.
- **Fichiers** (`WebBackupFiles`, `BackupLaunchers.wasmJs.kt`) : `BackupFileStore.canAutoSave` est vrai si le navigateur sait réécrire un fichier choisi (`showSaveFilePicker`), sinon chaque sauvegarde est un téléchargement. Le fichier automatique est gardé dans IndexedDB. Les fenêtres de fichiers doivent s'ouvrir directement à l'appui, sinon le navigateur les bloque.
- **Installation, protection des données, nouvelle version** : `PlatformFeatures` (`WebPlatformFeatures` sur le web, `NoPlatformFeatures` sur Android). Les messages déjà vus sont notés dans le stockage local du navigateur, pas dans la base.
- **Navigation** : l'adresse suit l'écran ouvert (`#skyjo/12`), les boutons du navigateur fonctionnent.
- **Mise en ligne** (`web.yml`) : Cloudflare Pages, projet `sans-rancune`. Release normale : `sans-rancune.pages.dev` ; `main` : `main.sans-rancune.pages.dev` ; PR : `pr-<numéro>.sans-rancune.pages.dev`. Une version d'essai est construite et testée, sans aller sur l'adresse principale. Sans les secrets `CLOUDFLARE_API_TOKEN` et `CLOUDFLARE_ACCOUNT_ID`, rien n'est mis en ligne. Deux jobs : `web` construit et teste le site, `deploy` met en ligne ce même site. Panne de Cloudflare : seul `deploy` échoue ; le relancer seul suffit.

### Reste à faire (étape 5)

- **Sauvegarde sur iPhone** : enregistrement, partage et import à essayer dans Safari et dans l'application installée.

## Tests

- `domain` : tests sur JVM et WebAssembly, couverture d'au moins 90 % des lignes et des branches (chaque côté d'une condition). Refus que plusieurs vérifications peuvent donner : `assertRefused("extrait du message") { … }` dit laquelle, au lieu d'`assertFailsWith`.
- Contrôle d'impact entre variantes (`<Jeu>VariantImpactTest`), sur des parties au hasard, toujours les mêmes : toutes les combinaisons donnent les scores d'un second calcul, écrit d'après [REGLES.md](REGLES.md) sans le moteur (`<Jeu>ReferenceScores`) ; seules les paires de variantes déclarées changent l'effet l'une de l'autre ; une modification suivie d'une correction ne bloque aucune manche. Dans l'appli, l'aperçu de la saisie est le score enregistré (`<Jeu>PreviewAllVariantsTest`) et chaque interrupteur ne change que sa variante (`<Jeu>VariantSwitchesTest`).
- Sauvegardes d'exemple figées, une par jeu (`app/src/test/resources/backups`, `BackupSamplesTest`) : elles doivent toujours se relire à l'identique. Un fichier existant ne change jamais ; nouveau format ou nouvelle donnée : en ajouter un. Scores attendus calculés à la main d'après [REGLES.md](REGLES.md).
- Chaque variante, activée seule dans la vraie base, au départ et en cours de partie, puis sauvegardée et importée (`BackupAllVariantsTest`). Les variantes sont lues dans leur classe : une nouvelle, oubliée dans la base ou la sauvegarde, fait échouer le test.
- Une partie entière par jeu, jouée à l'écran dans la vraie application sous Robolectric (`PapayooFullGameTest`, `SkyjoFullGameTest`, `SkullKingFullGameTest`, `CounterFullGameTest`, gestes communs dans `testing/FullGameTest`). Les joueurs y sont ajoutés sans la fenêtre de saisie, qui bloque Robolectric.
- Oublis que le compilateur ne voit pas, cherchés dans le texte du code : écrans, adresses web, écrans de saisie, ViewModels absents de Koin (`NavigationWiringTest`), tests et contrôles propres à chaque jeu (`GameFilesTest`).
- Erreurs volontaires automatiques (`:domain:pitest`, Pitest 1.31) : à la demande, jamais en CI. L'outil introduit des centaines de petites erreurs dans les règles et liste les lignes où aucun test ne les voit ; beaucoup sont sans effet, à examiner une par une. Il ne remplace pas les erreurs volontaires choisies à la main : il ne connaît ni l'ordre des variantes ni une règle oubliée.
- Écrans : captures Roborazzi comparées à `app/src/test/snapshots`.
- Base : tests sur émulateur (`app/src/androidTest`).
- Enregistrements interrompus (`*InterruptedWriteTest`, vraie base sous Robolectric) : chaque action qui écrit plusieurs lignes échoue à la première, puis à la deuxième, jusqu'à la dernière (`testing/WriteFailures`). Après chaque panne, la base doit être celle d'avant. Une nouvelle action de ce genre s'ajoute au test de son jeu.
- Version web : `web/smoke/smoke.mjs` dans Chrome, à chaque passage de `web.yml`, job `web` (démarrage, base gardée, hors ligne, réseau lent, base refusée, affichage coupé, import et téléchargement d'une sauvegarde, nouvelle version, page demandée pendant l'installation).
- Téléphones simulés : `web/smoke/phones`, lancé à la demande par `phones.yml`. Une partie de chaque jeu dans Chrome et dans l'appli sur Android ; avant une publication, essai court de Safari sur iPhone et sur Mac ([ADR 0007](adr/0007-telephones-simules.md)).
