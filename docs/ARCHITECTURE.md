# Architecture

Kotlin Multiplatform et Compose Multiplatform, comme papayo-reloaded et skyjobar. Décisions : [ADR](adr/README.md).

## Modules

| Module | Contenu | Dépend de |
|---|---|---|
| `domain` | Règles des noms de joueurs, types de jeux, un paquet par jeu (`papayoo`, `skyjo`) avec ses règles, et les interfaces des dépôts (`repository`, `settings`, `backup`). Kotlin pur | rien |
| `shared` | Base Room, dépôts, ViewModels, écrans, thème, textes, icônes | `domain` |
| `app` | Point d'entrée Android, base sur Android, tests d'écran et tests sur émulateur | `shared` |

Le module `web` viendra à l'étape 5. D'ici là, la CI vérifie que `shared` compile pour WebAssembly.

### À reprendre avec le module `web` (étape 5)

Corrections de papayo-reloaded, à ne pas perdre en recopiant son module `web` :

| Défaut | Correction | Source |
|---|---|---|
| Safari 27.2 : écran vide, plantage à « Nouveau joueur » | Appels à Skiko protégés à l'assemblage du site : `web/webpack.config.d/safari-27-2.js` et `web/webpack/skiko-sans-appel-terminal.js`. À retirer quand Safari 27.2 ne sera plus utilisé | [PR 67](https://github.com/Apps-505/papayo-reloaded/pull/67) |
| Affichage coupé par le navigateur (surtout sur iPhone) : écran blanc | Rechargement de la page par le script du site (`papayoo-web.js`), coupure simulée par le test de fumée | [PR 54](https://github.com/Apps-505/papayo-reloaded/pull/54) |
| Rechargement trop rapide : retour sur « Nouvelle partie » | Attente de 3 secondes avant de recharger | [PR 57](https://github.com/Apps-505/papayo-reloaded/pull/57) |

Sauvegarde sur le web : l'écran, le fichier et l'import sont prêts dans `shared` ; il manque ce qui dépend du navigateur (`BackupLaunchers.wasmJs.kt`, sans effet aujourd'hui, `BackupFileStore` et `AppInfo`). À reprendre de skyjobar : choix du fichier, téléchargement à la place du fichier automatique dans Safari et Firefox, autorisation à redemander, protection du stockage.

Reprendre aussi l'essai court dans Safari avant publication ([ADR 0030 de papayo-reloaded](https://github.com/Apps-505/papayo-reloaded/blob/main/docs/adr/0030-test-safari-minimal.md)) : sur Mac, il échoue si l'écran est vide.

## Couches

Écran Compose → ViewModel → dépôt (interface) → DAO Room. Les ViewModels ne connaissent que des interfaces ; celles des dépôts sont dans `domain`, leur mise en œuvre (`Default…`) dans `data`, qu'un écran n'importe jamais (contrôlé par la CI, `verifier-robustesse`). Koin assemble le tout (`di/`, et `data/di/` pour ce qui est propre à Android).

## Navigation

`shared/ui/navigation` : une destination par écran, et une barre du bas (`BottomBar`) sur les écrans de premier niveau (`TopLevel`). Les noms de série des destinations serviront d'adresses à la version web.

## Écrans des jeux

- `feature/home` et `feature/newgame` : communs à tous les jeux. `PlayableGame` liste les jeux jouables.
- `feature/history` : l'historique de tous les jeux. `feature/gamelist` : ce que l'accueil et l'historique ont en commun. `GameSummary` résume une partie quel que soit le jeu ; un nouveau jeu y ajoute sa conversion et ses réglages (`GameSettingsUi`).
- `feature/stats` : statistiques d'un joueur. Les calculs sont dans `domain` : `PapayooPlayerStats` et `SkyjoPlayerStats` choisissent ce qui compte dans leur jeu, `domain/stats` fait les moyennes et les décomptes communs.
- `feature/game`, `feature/setup` et `feature/editgame` : morceaux d'écran communs, sans règle de jeu (en-tête, classement, graphe, tableau des manches, joueurs à table, cadre de « Modifier la partie »).
- `feature/papayoo` et `feature/skyjo` : un paquet par jeu, avec `newgame`, `setup` (réglages), `game`, `round` et `editgame`. Un jeu n'utilise jamais le paquet de l'autre.
- Code propre à un jeu, dans tous les modules : il porte le nom du jeu (`PapayooGameScreen`, `skyjoChangeText`), selon la règle commune « Découpage et noms » (`regles/code.md`, § 4), contrôlée par la CI.
- Le contenu de chaque volet est séparé de sa fenêtre, pour être capturé par les tests d'écran.
- Boutons : toujours ceux de `ui/components/Buttons.kt` ([ADR 0003](adr/0003-boutons-communs.md)).

## Sauvegarde

Décision et format : [ADR 0004](adr/0004-sauvegarde-json.md). Règles : [REGLES.md](REGLES.md), § 8.

| Élément | Rôle |
|---|---|
| `data/backup/BackupMapper` | Écrit le fichier ; le lit et le vérifie en entier |
| `PapayooBackupMapper`, `SkyjoBackupMapper` | Partie d'un jeu ↔ fichier |
| `BackupRepository` | Export, vérification (`CheckedBackup`), et import en une transaction |
| `BackupExporter` | Fait une sauvegarde et note sa date |
| `BackupFileStore` | Accès aux fichiers, propre à la plateforme (`AndroidBackupFiles`) |
| `rememberBackupLaunchers` | Fenêtres de la plateforme : choix d'un fichier, partage |
| `EndOfGameBackupHost` | Sauvegarde de fin de partie, présente sur tous les écrans |

- La fin de partie est détectée en observant les parties, une fois la manche enregistrée. Un import ne la déclenche pas.
- `PapayooGameWriter` et `SkyjoGameWriter` écrivent une partie complète ; la création, la copie et l'import passent par eux.
- Un nouveau jeu ajoute sa liste au fichier, son convertisseur, et incrémente la version du format.

## Base de données

Une seule base, `tableur-plus.db`.

| Table | Contenu |
|---|---|
| `players` | Joueurs, communs à tous les jeux. Unicité sur `name_key`, le nom en minuscules calculé par `PlayerNames` |
| `games` | Parties de tous les jeux : `type`, dates, fin, partie d'origine d'une copie |
| `game_players` | Places autour de la table |
| `rounds` | Manches : numéro, reprise ou non d'une partie d'origine |
| `setup_changes`, `setup_change_players` | Changements en cours de partie et joueurs présents ensuite |
| `series`, `series_games` | Séries de parties d'un jeu et leurs parties ([ADR 0005](adr/0005-series.md)) |
| `app_settings` | Réglages de l'appli, une seule ligne : thème, fichier et dates de sauvegarde |

Ce qui est propre à un jeu est dans des tables à son nom, qui complètent `games`, `rounds` et `setup_changes`. Papayoo :

| Table | Contenu |
|---|---|
| `papayoo_games` | Cible, variantes, premier donneur, sens ; couleur et mode de la saisie en cours |
| `papayoo_rounds`, `papayoo_scores` | Cible de la manche, couleur et détenteurs ; points des plis et paris |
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

Le dépôt d'un jeu (`PapayooRepository`, `SkyjoRepository`) écrit les deux familles de tables en une seule transaction. Les réglages proposés à « Nouvelle partie » se déduisent des parties enregistrées (`PapayooNewGameSettings`, `SkyjoNewGameSettings`) : aucune table ne les garde.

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

## Séries

Règles : [REGLES.md](REGLES.md), § 9. `SeriesStandings` (`domain/series`) calcule le cumul à partir de parties résumées, quel que soit le jeu ; `SeriesRepository` range les parties et supprime une série vide. `feature/series` contient l'écran d'une série, le choix des séries (`SeriesPicker`, `SeriesPanel`, communs à « Nouvelle partie » et à l'historique) et les liens d'une partie vers ses séries. `NewGameSeries` décide des séries cochées au départ. Un nouveau jeu ajoute la ligne « Série » à sa « Nouvelle partie ».

## Tests

- `domain` : tests sur JVM et WebAssembly, couverture d'au moins 90 %.
- Écrans : captures Roborazzi comparées à `app/src/test/snapshots`.
- Base : tests sur émulateur (`app/src/androidTest`).
