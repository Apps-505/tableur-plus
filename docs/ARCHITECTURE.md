# Architecture

Kotlin Multiplatform et Compose Multiplatform, comme papayo-reloaded et skyjobar. Décisions : [ADR](adr/README.md).

## Modules

| Module | Contenu | Dépend de |
|---|---|---|
| `domain` | Règles des noms de joueurs, types de jeux ; bientôt les règles de chaque jeu. Kotlin pur | rien |
| `shared` | Base Room, dépôts, ViewModels, écrans, thème, textes, icônes | `domain` |
| `app` | Point d'entrée Android, base sur Android, tests d'écran et tests sur émulateur | `shared` |

Le module `web` viendra à l'étape 5. D'ici là, la CI vérifie que `shared` compile pour WebAssembly.

## Couches

Écran Compose → ViewModel → dépôt (interface) → DAO Room. Les ViewModels ne connaissent que des interfaces ; Koin assemble le tout (`di/`, et `data/di/` pour ce qui est propre à Android).

## Navigation

`shared/ui/navigation` : une destination par écran, et une barre du bas (`BottomBar`) sur les écrans de premier niveau (`TopLevel`). Les noms de série des destinations serviront d'adresses à la version web.

## Base de données

Une seule base, `tableur-plus.db`.

| Table | Contenu |
|---|---|
| `players` | Joueurs, communs à tous les jeux. Unicité sur `name_key`, le nom en minuscules calculé par `PlayerNames` |
| `games` | Parties de tous les jeux : `type`, dates, fin, partie d'origine d'une copie |
| `game_players` | Places autour de la table |
| `rounds` | Manches : numéro, reprise ou non d'une partie d'origine |
| `setup_changes`, `setup_change_players` | Changements en cours de partie et joueurs présents ensuite |
| `app_settings` | Réglages de l'appli, une seule ligne |

Ce qui est propre à un jeu ira dans des tables `papayoo_*` et `skyjo_*`, qui référencent `games`, `rounds` et `setup_changes`.

- Supprimer une partie supprime ses manches et ses changements, jamais ses joueurs ; ses copies restent.
- Un joueur assis à une table, au départ ou après un changement, ne peut pas être supprimé de la base.

### Versions du schéma

| Version | Contenu |
|---|---|
| 1 | Tables communes |

## Tests

- `domain` : tests sur JVM et WebAssembly, couverture d'au moins 90 %.
- Écrans : captures Roborazzi comparées à `app/src/test/snapshots`.
- Base : tests sur émulateur (`app/src/androidTest`).
