# Règles de travail des agents (Claude et autres assistants de code)

## Règles communes : à lire en premier

Avant tout travail, lire les règles communes des projets Apps-505 : le sommaire [`RULES.md`](https://github.com/Apps-505/standards/blob/main/RULES.md) ([texte brut](https://raw.githubusercontent.com/Apps-505/standards/main/RULES.md)), puis les fichiers de `regles/` qu'il indique selon le travail. Elles s'appliquent ici : façon de travailler avec le propriétaire, PR et fusion automatique, tests, données, documentation, pièges connus.

- Dans Claude Code, le hook de démarrage `.claude/hooks/regles-communes.sh` charge `RULES.md` et `regles/travail.md` dans le contexte à chaque session, copie les autres fichiers en local, et avertit s'ils sont inaccessibles. `.claude/hooks/rappel-regles.sh` suspend une fois l'action qui relève de l'un d'eux et en donne le texte : l'appliquer, puis relancer l'action.
- Dans une session cloud, le hook `.claude/hooks/maven-central.sh` fait passer Gradle par un miroir de Maven Central (`regles/ci.md` § 9). S'il n'a pas tourné, le lancer avant de compiler.
- **Si `RULES.md` est inaccessible**, commencer la réponse par un avertissement au propriétaire (« ⚠️ Règles communes inaccessibles : … ») et ne pas deviner leur contenu.
- Ce fichier ne contient que ce qui est propre à tableur-plus. Si une règle d'ici contredit une règle commune, le signaler et demander au propriétaire laquelle suivre.

## Propre à tableur-plus

- Règles fonctionnelles : [docs/REGLES.md](docs/REGLES.md), qui fait foi (règles communes, § 11).
- **Jeu, variante, succès ou donnée enregistrée à ajouter ou à modifier** : dérouler les listes de [docs/AJOUTER.md](docs/AJOUTER.md), avant de coder puis avant d'envoyer. Pour toute PR : réorganisation et nouveauté jamais ensemble.
- Les règles des jeux restent dans le module `domain` (Kotlin pur, fonctions pures, testées) ; les écrans n'en contiennent pas. Les jeux ne partagent pas leur moteur de calcul.
- Jeux à passer au contrôle du découpage (`regles/code.md`, § 4), avant d'envoyer du Kotlin : `papayoo skyjo counter skullking`. Nouveau jeu : l'ajouter ici et dans `.github/workflows/android.yml`.
- Couverture Kover de `domain` : au moins 90 % des lignes et 90 % des branches (la CI échoue en dessous).
- Le code commun (`domain`, `shared`) doit toujours compiler pour Android et pour le web (WebAssembly).
- Base : tables communes à tous les jeux, et tables propres à un jeu préfixées par son nom ([ADR 0002](docs/adr/0002-base-commune.md)).
- **Essais sur téléphones simulés** (`phones.yml`, [ADR 0007](docs/adr/0007-telephones-simules.md)) : l'agent les lance lui-même (*Run workflow*) et attend leur réussite :
  - avant de fusionner une PR qui touche la base, les sauvegardes, le code propre au web (`web/`, `wasmJsMain`) ou une dépendance en version majeure : sur la branche de la PR ;
  - avant chaque publication : sur `main`, avec la case « Avant publication » (`-F inputs[safari]=true`), et rappeler au propriétaire l'essai sur un vrai iPhone (`README.md`) ;
  - « Safari sur Mac » annulé faute de machine : relancer une fois, puis continuer et le signaler au propriétaire. Essai en échec : corriger d'abord ;
  - avertissement « panne du simulateur, partie rejouée » : lire l'échec du premier essai et le signaler au propriétaire.
- Nom de l'appli : **Sans rancune** ; `tableur-plus` et `tableurplus` restent les noms du dépôt et du code. Identifiant Android : `com.apps505.sansrancune`, à ne plus changer ([ADR 0008](docs/adr/0008-nom-et-identifiant.md)).
- Modèles à suivre : papayo-reloaded pour le Papayoo, skyjobar pour le Skyjo.

## Où trouver quoi

- Présentation, commandes et avancement : [README.md](README.md).
- Architecture : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
- Listes à suivre pour ajouter un jeu, une variante, un succès ou une donnée : [docs/AJOUTER.md](docs/AJOUTER.md).
- Décisions techniques : [docs/adr/](docs/adr/README.md).
- Guide utilisateur : [docs/GUIDE.md](docs/GUIDE.md).
- Politique de confidentialité : [PRIVACY.md](PRIVACY.md), à mettre à jour si les données utilisées, les autorisations ou l'accès à Internet changent.
- Fonctionnalités retenues, dans l'ordre, et idées gardées : [docs/PROPOSITIONS.md](docs/PROPOSITIONS.md).
