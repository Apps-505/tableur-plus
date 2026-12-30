# Sans rancune

*Scores sans animosité.*

Application pour **compter les points au Papayoo, au Skyjo, au Skull King et, avec un compteur à régler soi-même, à tout autre jeu**, avec les mêmes joueurs et un seul historique. Elle regroupe [papayo-reloaded](https://github.com/Apps-505/papayo-reloaded) et [skyjobar](https://github.com/Apps-505/skyjobar). Android d'abord, puis version web installable, utilisable hors ligne.

> Nom et logo officiels depuis le 2026-12-27 ([ADR 0008](docs/adr/0008-nom-et-identifiant.md)). Le dépôt et le code gardent le nom de travail `tableur-plus`.

## Avancement

| Étape | Contenu | État |
|---|---|---|
| 1. Socle | Structure, CI, base commune, joueurs | Fait |
| 2. Papayoo | Règles, saisie et parties | Fait |
| 3. Skyjo | Règles, saisie et parties | Fait |
| 4. Commun | Historique, statistiques, réglages et sauvegarde | Fait |
| 5. Web | Version web, essais sur téléphones simulés, arrêt des anciennes applis | En cours |
| 6. Compteurs | Compteur à régler soi-même, pour tout autre jeu | Fait |
| 7. Skull King | Règles, variantes, saisie et parties | Fait |

## Prérequis

JDK 17, SDK Android 37.1. Appareil ou émulateur : Android 12 (API 31) minimum.

## Commandes

```bash
./gradlew assembleDebug                      # APK de debug : app/build/outputs/apk/debug/
./gradlew :domain:allTests                   # tests des règles (JVM et WebAssembly)
./gradlew :domain:koverHtmlReport            # couverture : domain/build/reports/kover/html/
./gradlew :domain:pitest -Pclasses='skyjo.rules.*'  # erreurs qu'aucun test ne voit ; sans -Pclasses : tout domain
./gradlew :app:verifyRoborazziDebug          # tests unitaires et d'écran (comparaison aux références)
./gradlew :app:recordRoborazziDebug          # tests d'écran (nouvelles références)
./gradlew connectedDebugAndroidTest          # tests de la base (appareil ou émulateur)
./gradlew :shared:compileKotlinWasmJs        # le code commun compile pour le navigateur
./gradlew :web:wasmJsBrowserDistribution     # site : web/build/dist/wasmJs/productionExecutable/
(cd web/smoke && npm ci && npm run smoke)    # test du site dans Chrome
(cd web/smoke/phones && node run.mjs local)  # une partie de chaque jeu, Chrome réglé comme un téléphone
./gradlew ktlintCheck detekt lintDebug       # style et analyse statique
CI=true ./gradlew assembleDebug              # comme la CI : les avertissements du compilateur sont bloquants
```

Sans ordinateur : chaque passage de la CI produit un APK de debug, dans l'onglet **Actions** de GitHub (artefact `tableur-plus-debug-apk`).

## Organisation du code

```
domain/   Kotlin Multiplatform (JVM + WebAssembly) : règles des jeux et des joueurs
shared/   Kotlin Multiplatform (Android + WebAssembly), Compose Multiplatform : base Room, dépôts, écrans, thème, textes
app/      Application Android : point d'entrée, tests d'écran, tests de la base
web/      Version web : point d'entrée, page, version hors ligne, test dans Chrome
tools/    Générateur des icônes de joueurs
```

Règles fonctionnelles, qui font foi : [docs/REGLES.md](docs/REGLES.md). Guide utilisateur : [docs/GUIDE.md](docs/GUIDE.md). Suite prévue et idées gardées : [docs/PROPOSITIONS.md](docs/PROPOSITIONS.md). Choix techniques : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) et [docs/adr/](docs/adr/README.md). Politique de confidentialité : [PRIVACY.md](PRIVACY.md). Règles de travail des agents : [AGENTS.md](AGENTS.md).

## Versions et Releases

- `versionCode` : nombre de commits, calculé par la CI. `versionName` : l'étiquette de la Release ; entre deux Releases, `tableurplus.version` dans `gradle.properties`.
- Un agent prépare la version (CHANGELOG et numéro), puis le propriétaire publie une [Release](https://github.com/Apps-505/tableur-plus/releases) `vX.Y.Z`. `release.yml` vérifie, compile et joint l'APK `tableur-plus-X.Y.Z.apk`.
- `web.yml` met le site en ligne sur Cloudflare Pages : <https://sans-rancune.pages.dev> pour une Release normale, <https://main.sans-rancune.pages.dev> pour `main`, `https://pr-<numéro>.sans-rancune.pages.dev` pour une PR. Il faut les secrets `CLOUDFLARE_API_TOKEN` (permission *Account › Cloudflare Pages › Edit*) et `CLOUDFLARE_ACCOUNT_ID`, accessibles à ce dépôt ; sans eux, le site est seulement construit et testé.

Avant de publier, l'agent lance `phones.yml` (« Téléphones simulés ») sur `main` avec la case « Avant publication » : [ADR 0007](docs/adr/0007-telephones-simules.md). Puis, sur un vrai iPhone si possible (5 minutes, version de test) :

- ajouter des joueurs au clavier, faire défiler « Nouvelle partie » et saisir une manche ;
- ajouter l'appli à l'écran d'accueil, puis l'ouvrir en mode avion : la partie est toujours là ;
- enregistrer la sauvegarde proposée en fin de partie.

Procédure détaillée : [README du repo standards](https://github.com/Apps-505/standards#publier-une-version-depuis-un-téléphone).

## Signature

Clé de test : secrets de l'organisation `DEBUG_KEYSTORE_BASE64` et `DEBUG_KEYSTORE_PASSWORD`, à rendre accessibles à ce dépôt. Un nouvel APK s'installe alors par-dessus le précédent sans perdre les données. Sans eux, la CI de `main` et `release.yml` échouent ; une PR est compilée avec une clé jetable.

Clé de publication : à créer avant la première publication. D'ici là, seul l'APK signé avec la clé de test est joint aux Releases.

## Licence

Tous droits réservés : voir [LICENSE](LICENSE). Les polices et les icônes des joueurs gardent leur licence ([docs/licenses/](docs/licenses/)).
