# Ajouter un jeu, une variante, un succès ou une donnée

Listes à suivre, en plus des règles communes ([AGENTS.md](../AGENTS.md)). Lire « Dans tous les cas », puis chaque liste concernée :

| Ajout | Listes à suivre |
|---|---|
| Un jeu | Les quatre : ses variantes, ses succès, ses tables et sa sauvegarde |
| Une variante | « Une variante » ; « Une donnée enregistrée » pour son réglage, et pour la saisie si elle demande plus ; « Un succès » si elle en donne un |
| Un succès | « Un succès » |
| Une donnée | « Une donnée enregistrée » |

Les fichiers sont cités par leur nom, unique dans l'appli : `git ls-files | grep <nom>`. `<Jeu>` : `Papayoo`, `Skyjo`…

## Dans tous les cas

### Avant de coder

- [ ] Points « À décider » de l'étape ([PROPOSITIONS.md](PROPOSITIONS.md)) et cas limites tranchés par le propriétaire, puis écrits dans [REGLES.md](REGLES.md).
- [ ] **Réorganisation et nouveauté jamais dans la même PR.** Code existant à réorganiser : d'abord une PR `refactor:` sans changement visible (ni règle, ni texte, ni capture, ni schéma, ni format de sauvegarde), fusionnée avant la nouveauté.

### Avant d'envoyer

- [ ] **Tests** : règles communes, [§ 6](https://github.com/Apps-505/standards/blob/main/regles/tests.md) : quel test pour quel changement, commandes, erreurs volontaires (exemple de tableau : [PR #44](https://github.com/Apps-505/tableur-plus/pull/44)).
- [ ] `./gradlew :shared:compileKotlinWasmJs` : la version web compile. Les autres commandes sont dans le [README](../README.md#commandes).
- [ ] Écran modifié : procédure `captures-reference`.
- [ ] Texte modifié dans un écran joué par les téléphones simulés : `web/smoke/phones/scenario.mjs` adapté, puis `node run.mjs local`.
- [ ] Téléphones simulés (`phones.yml`), dans les cas prévus par [AGENTS.md](../AGENTS.md).
- [ ] Documentation : `REGLES.md`, `GUIDE.md`, `ARCHITECTURE.md` si la structure change, `CHANGELOG.md`, et étape retirée de `PROPOSITIONS.md`.

## Un jeu

Le compilateur donne une partie de la liste ([ADR 0009](adr/0009-lecture-commune.md)) ; le reste est à vérifier ici.

### Règles

- [ ] Moteur dans `domain/<jeu>` (`model`, `rules`, `stats`), sans rien reprendre du moteur d'un autre jeu. Il peut faire l'objet d'une première PR, avant `GameType`.
- [ ] **Sens du score** : `SavedGame.scoreOrder` ([ADR 0015](adr/0015-sens-du-score.md)). Séries, meilleure manche, moyennes et succès communs le suivent. Dans le code commun, ne jamais comparer deux scores sans lui. `REGLES.md`, § 7 et 9 : préciser les règles si le plus grand gagne.
- [ ] Limite ou cible (`ChartScale`, `RankedPlayer.progress`) : `null` si le jeu n'en a pas.
- [ ] Fonctions communes à tous les jeux, prévues dès le moteur : fin automatique et à la main, reprise, copie, correction et suppression de la dernière manche, joueurs qui partent, arrivent ou reviennent, saisie gardée avant validation, ex æquo.

### Ce que le compilateur exige

- [ ] `GameType` : ajouter le jeu **à la fin**, avec un `code` définitif. Puis `SavedGame` et `PlayableGame` (nom, icône `game_<jeu>.xml`), et compléter chaque `when` signalé.
- [ ] Succès : `<Jeu>Achievements` donne le déroulement de la partie (`course`) et les succès propres au jeu (`of`), au moins un aujourd'hui (`GameCourseTest`). Puis « Un succès » pour chacun.
- [ ] Aucun `else` ajouté dans un `when` sur `GameType`, `SavedGame`, `PlayableGame`, `ShownGame`, `Achievement`, `GameSettingsUi` ou `GameStatsUi` : il ferait taire le compilateur pour le jeu suivant. À relire dans le diff.

### Ce que le compilateur ne voit pas

- [ ] Nom du jeu réservé dans `CounterNames` : un compteur ne peut pas le prendre. `CounterNamesTest` signale l'oubli.
- [ ] Base : tables `<jeu>_*` ([ADR 0002](adr/0002-base-commune.md)), entités et DAO dans `TableurPlusDatabase`, procédure `migration-room`.
- [ ] Koin : DAO et dépôt dans `RepositoryModule`, ViewModels dans `ViewModelModule`. `KoinModulesTest` voit un dépôt oublié ; `NavigationWiringTest`, un ViewModel oublié.
- [ ] Sauvegarde : liste du jeu dans `BackupFile`, `<Jeu>BackupMapper`, et **`CURRENT_VERSION` incrémentée** ([ADR 0004](adr/0004-sauvegarde-json.md)). Voir « Une donnée enregistrée ».
- [ ] Navigation : destinations dans `Destinations`, avec un `@SerialName` propre au jeu (adresse sur le web), et écrans dans `TableurPlusNavHost`. Écran où l'on saisit quelque chose : l'ajouter aussi à `entryScreens`, sinon recharger la page pour une mise à jour effacerait la saisie. `NavigationWiringTest` signale chaque oubli.
- [ ] Copie depuis l'historique (`HistoryViewModel.duplicate`) : une partie arrivée à sa fin demande d'abord une nouvelle fin, sinon la copie échoue.
- [ ] Écrans : composants communs de l'[ADR 0013](adr/0013-pages-homogenes.md) (en-tête, choix, cases de joueurs, messages, fenêtres à une seule case), puis les questions de « Relire un écran » ([`pages.md`](https://github.com/Apps-505/standards/blob/main/regles/pages.md)).
- [ ] Choix du jeu sur un téléphone étroit (`SMALL_PHONE`) : `NewGameFrame`, `HistoryFilters` et `StatsGameChoice` affichent un bouton par jeu ; capture de chacun.
- [ ] Scores négatifs ou plus longs que ceux des autres jeux : clavier de saisie, classement, tableau des manches et graphe.
- [ ] « Nouvelle partie » : ligne « Série » (`SeriesPanel`), et réglages repris de la dernière partie (`<Jeu>NewGameSettings`).
- [ ] Statistiques : tranches de la répartition des manches (`<Jeu>PlayerStats.BINS`), fixes pour tout le jeu, à décider avec le propriétaire.
- [ ] Jeu qui en réunit plusieurs, comme un compteur au choix : un cas de `ShownGame` pour chacun ([ADR 0016](adr/0016-jeu-affiche.md)), et séparer leurs parties. `DefaultSeriesRepository` sépare déjà les séries de chaque compteur ([ADR 0017](adr/0017-base-des-compteurs.md)) ; `PlayedGame` sépare le classement, « Touche-à-tout » et le choix des séries ; `BackupMapper.checkSeries`, `importSeries` et les statistiques ne distinguent que le type de jeu. Elles mélangeraient sans erreur des parties sans rapport, ou de sens de score contraire.
- [ ] Nom du jeu ajouté au contrôle du découpage : `AGENTS.md` **et** `.github/workflows/android.yml` (`jeux:`).
- [ ] Textes qui citent les jeux : `README.md`, `GUIDE.md`, `REGLES.md` (§ 1, 7 et 9), `ARCHITECTURE.md` (tables), `web/src/wasmJsMain/resources/index.html` et `manifest.webmanifest`.
- [ ] Signe nouveau à l'écran (couleur de carte, symbole) : l'ajouter à `symbols.ttf` ([ARCHITECTURE.md](ARCHITECTURE.md#version-web)).

### Tests

- [ ] `<Jeu>FullGameTest`, d'après `FullGameTest` : une partie entière à l'écran, de la création au gagnant, classement vérifié après chaque manche. Le choix d'une série et « Modifier la partie » y sont essayés d'office.
- [ ] `<Jeu>InterruptedWriteTest` : enregistrement interrompu à chaque ligne. `GameFilesTest` signale un de ces tests ou `<Jeu>RepositoryTest` manquant, et un jeu absent du contrôle du découpage.
- [ ] Doublures et exemples : `Fake<Jeu>Repository`, `<Jeu>Games`.
- [ ] Tests communs qui citent chaque jeu, à compléter sans les assouplir : `SavedGameTest`, `EveryAchievementTest`, `HistoryViewModelTest`, `AchievementsViewModelTest`, `GameTypeTest` (sans changer les codes existants).
- [ ] Jeu à variantes : son catalogue et ses propres `<Jeu>VariantCatalogTest`, `<Jeu>VariantImpactTest` avec `<Jeu>ReferenceScores` et `<Jeu>RandomGames`, `<Jeu>PreviewAllVariantsTest` et `<Jeu>VariantSwitchesTest`. Rien ne signale leur absence : les lister dans la PR.
- [ ] Sauvegarde d'exemple `<jeu>-v<version>.json`, lue par `BackupSamplesTest`.
- [ ] Partie du jeu ajoutée à `BackupAllGamesTest`, ses variantes à `BackupAllVariantsTest`, et partie ajoutée à `savedGames` (`SavedGames.kt`).
- [ ] `<Jeu>RepositoryTest` sur émulateur, captures de chaque écran, une partie du jeu dans `scenario.mjs`.

## Une variante

**D'abord** : règles communes, [§ 13](https://github.com/Apps-505/standards/blob/main/regles/variantes.md). Avant de coder : doublons, effets avec chaque autre variante, ordre de comptage, vie d'une partie, puis tests vus en échec. La liste ci-dessous dit où intervenir dans l'appli.

**Piège** : une variante ajoutée avec une valeur par défaut compile partout, même si elle n'est ni enregistrée ni affichée. Premier essai du 2026-12-27 sur `PapayooVariants` : les tests des règles, de la base et de la sauvegarde passaient tous. Depuis, `BackupAllVariantsTest` signale une variante absente de la base ou de la sauvegarde, et le catalogue, un nom ou une description oubliés. Une variante du catalogue absente du contrôle d'impact, de l'aperçu ou des interrupteurs fait aussi échouer leurs tests. Une explication du score à l'écran peut toujours passer inaperçue. Chercher donc tous les endroits d'une variante existante, et traiter chacun :

```bash
git grep -lE "payooOneBonus|PAYOO_ONE|variant_payoo_one"   # Papayoo
git grep -lE "meFirst|ME_FIRST|me_first"                   # Skyjo, simple rappel sans calcul
```

- [ ] **Réglage** : `PapayooVariants` ou `SkyjoVariants`, désactivé par défaut pour les parties existantes. Décider si les modes prêts à jouer du Skyjo l'activent.
- [ ] **Calcul d'une manche** : `<Jeu>RoundScorer`, score et contrôle de la saisie (`validate`).
- [ ] **Calcul de la partie** : `<Jeu>GameEngine`, si la règle dépend des manches d'avant. Vérifier alors :
  - une manche corrigée ou supprimée ;
  - une variante activée ou retirée en cours de partie ;
  - un joueur qui part, arrive ou revient ;
  - une partie dupliquée puis continuée ;
  - des manches d'avant sans l'information nécessaire.
- [ ] **Ordre des règles** : place de la variante et exemples chiffrés dans `REGLES.md` (§ 13, étapes 3 et 4).
- [ ] **Aperçu de la saisie** : `<Jeu>RoundEntryLogic` appelle directement `<Jeu>RoundScorer`, sans passer par le moteur. Il ne connaît des manches d'avant que ce que le ViewModel lui donne (totaux, vengeances en attente), ou de `PapayooGameLifecycle.preview`, qui rejoue la partie avec le moteur (Score exact) : l'aperçu et le score enregistré peuvent donc différer. `<Jeu>PreviewAllVariantsTest` vérifie qu'ils sont égaux, en saisie **et** en correction de la dernière manche : y ajouter la variante.
- [ ] **Autres appels à `validate`** : dépôt (`Default<Jeu>Repository`) et import (`<Jeu>BackupMapper`). Contrôle qui a besoin des manches d'avant : l'ajouter aux trois.
- [ ] **Saisie** : écrans `<jeu>/round` ; au Papayoo, saisie rapide **et** détaillée. Information demandée en plus : « Une donnée enregistrée ». Information aujourd'hui facultative dont la variante a besoin (qui a ramassé le Papayoo) : obligatoire seulement quand la variante est active, comme le Payoo 1.
- [ ] **Enregistrement du réglage** : colonne dans les réglages de départ **et** dans ceux des changements en cours de partie, `PapayooVariantsMapper` ou `SkyjoSettingsMapper`, sauvegarde.
- [ ] **Catalogue** : une entrée dans `<Jeu>Variant` (`domain`, [ADR 0014](adr/0014-catalogue-des-variantes.md)). La compilation montre alors où ajouter son nom et sa description ; jamais de `else` dans un `when` sur le catalogue. Réglage sans entrée : `<Jeu>VariantCatalogTest` échoue.
- [ ] **Choix et libellés** : `<Jeu>VariantsSection`, en français et en anglais. Un interrupteur oublié compile, mais `<Jeu>VariantSwitchesTest` échoue.
- [ ] **Affichage du résultat** : ce qui explique le score dans la saisie, le tableau des manches et le détail d'une manche.
- [ ] **Rappel des règles** du jeu : `PapayooRulesDialog` ou `SkyjoRulesDialog`, avec un test qui la montre active et absente si elle ne l'est pas.
- [ ] **Statistiques** : décider si la variante compte dans le score d'une manche (`REGLES.md`, § 7), puis `<Jeu>PlayerStats`.
- [ ] **Succès** : décider si la variante en donne un (« Un succès »), ou change la condition d'un autre (`REGLES.md`, § 7, puis `<Jeu>Achievements`).
- [ ] **Contrôle d'impact**, avant le calcul :
  1. écrire la règle dans `<Jeu>ReferenceScores`, d'après `REGLES.md`, sans copier ni appeler le moteur ;
  2. ajouter la variante aux parties au hasard, `<Jeu>RandomGames`, avec des manches qui la déclenchent souvent, et vérifier leur nombre dans `<Jeu>VariantImpactTest` ;
  3. l'ajouter dans ce test à la liste des variantes (`alone` au Papayoo ; `counted` ou `reminded` au Skyjo) : il échoue tant qu'elle y manque, ou si les parties au hasard ne la déclenchent jamais ;
  4. paire signalée par le test : effet voulu, avec sa règle dans `REGLES.md` et un exemple chiffré dans les tests, la déclarer dans `linked` ; sinon, corriger le calcul. Règle absente ou pas claire : demander au propriétaire.
- [ ] **Tests** : ceux du § 13, étape 6, écrits avant le code ; l'interrupteur dans `<Jeu>VariantSwitchesTest` ; `PapayooVariantsMapperTest` ou `SkyjoSettingsMapperTest` ; réglage autre que oui ou non : ses valeurs à essayer dans `BackupAllVariantsTest` ; capture du choix.

## Un succès

Calculé à chaque lecture, jamais enregistré ([ADR 0012](adr/0012-succes.md)) : ni base, ni sauvegarde à modifier, et les parties déjà jouées comptent. Le prévenir : un succès ajouté apparaît aussitôt chez les joueurs qui l'avaient mérité.

### À décider avec le propriétaire, puis à écrire dans `REGLES.md`, § 7

- [ ] Nom en français et en anglais, condition exacte avec un exemple juste atteint et un exemple juste manqué, image.
- [ ] Un jeu ou tous ; un seul palier ou plusieurs.
- [ ] **Succès de manche ou de partie** (§ 7, « Deux sortes de succès ») : un joueur parti en cours ne garde que les succès de manche ; une copie ne donne que ceux de ses propres manches.
- [ ] Doublon : même condition qu'un succès existant, ou toujours obtenu en même temps qu'un autre.

### Où intervenir

- [ ] `Achievement` : une entrée, à la place voulue dans la liste affichée ; `game` à `null` pour tous les jeux ; paliers croissants.
- [ ] **Condition**, à un seul de ces endroits :

  | Succès | Où |
  |---|---|
  | Propre à un jeu | `<Jeu>Achievements.of`, manches reprises d'une autre partie exclues |
  | Commun, de manche | `GameCourse`, appelé par `Career.add` (`PlayerAchievements`) |
  | Commun, dû au résultat d'une partie | `Career.resultsOf` |
  | Commun, compté d'une partie à l'autre | `Career.count`, **avec `addUp`** : écrit directement dans `counts`, il serait donné par une copie |

- [ ] Deux scores à comparer : `SavedGame.scoreOrder`, jamais `<` ni `>` ([ADR 0015](adr/0015-sens-du-score.md)).
- [ ] `AchievementTexts` : nom, image et condition, signalés par la compilation ; textes en anglais dans `values`, en français dans `values-fr`. **Un texte laissé en français dans `values` n'est vu par aucun test** : relire les deux fichiers.
- [ ] Image : une icône du catalogue (`icon_*`) si un dessin convient ; sinon `tools/player-icons/achievements/<image>.svg`, dont `achievements.mjs` tire `achievement_<image>.xml` ([README](../tools/player-icons/README.md)). Nom et image uniques (`AchievementIconsTest`).

### Tests

- [ ] `EveryAchievementTest` : une partie où Camille l'obtient. Il échoue si la condition n'est jamais calculée ou si le jeu est faux.
- [ ] `<Jeu>AchievementsTest`, `GameCourseTest` ou `PlayerAchievementsTest` : condition juste manquée, atteinte et dépassée ; copie, joueur parti en cours ; chaque palier. Un ancien test qui échoue parce qu'il donne la liste exacte des succès obtenus : y ajouter le nouveau, ne pas l'assouplir.
- [ ] Erreurs volontaires : seuil décalé d'un, condition jugée sur les manches d'une copie.
- [ ] Procédure `captures-reference` : la page des succès et la carte des statistiques changent (nombre total).

## Une donnée enregistrée

- [ ] **Base** : procédure `migration-room`, qui pose aussi les questions au propriétaire (valeur dans les parties existantes, donnée facultative ou non).
- [ ] **Écriture et lecture** : `<Jeu>Entities`, `<Jeu>Mapper`, `<Jeu>GameWriter`. Création, copie et import passent par le même `<Jeu>GameWriter`.
- [ ] **Copie d'une partie** : `duplicateGame` recopie les manches et les changements entiers. Une donnée portée par la partie elle-même est à y ajouter, ou à écarter exprès.
- [ ] **Saisie en cours**, enregistrée avant validation : `PapayooEntryDraft` et `PapayooEntryMapper`, ou `SkyjoRoundDraft`. Penser à :
  - `players` et `isEmpty`, si la donnée cite un joueur ;
  - ce qu'elle devient quand la partie est modifiée ou la dernière manche supprimée ;
  - la reprise après un rechargement, et la correction de la dernière manche.
- [ ] **Sauvegarde** : `<Jeu>BackupGame` et `<Jeu>BackupMapper`, dans les deux sens. Version du format, d'après les ADR [0004](adr/0004-sauvegarde-json.md) et [0010](adr/0010-version-sauvegarde.md) :
  - champ facultatif sans effet sur un score : version gardée ;
  - **champ facultatif dont un score dépend**, et tout autre changement : `CURRENT_VERSION` incrémentée. Une appli plus ancienne refuse alors le fichier au lieu d'afficher un score faux.

  Tout champ ajouté ou modifié fait échouer `BackupFormatTest`, qui rappelle cette décision : compléter `backup-format/v<version>.txt` si la version est gardée, ou créer celui de la nouvelle version.
- [ ] **Anciennes sauvegardes** : les fichiers de `app/src/test/resources/backups` ne changent **jamais**. Ajouter un fichier qui contient la donnée, avec des scores calculés à la main, et l'ajouter à `saving the samples again loses nothing`. Version incrémentée : ce test échoue pour les anciens fichiers ; adapter la comparaison du numéro dans le test, pas les fichiers.
- [ ] **Donnée sans joueur** (réglage gardé, par exemple) : `DefaultBackupRepository.hasData` ne regarde que les joueurs ; sans le compléter, l'import ne préviendrait pas que l'appli contient déjà quelque chose.
- [ ] **Import** : une donnée incohérente (joueur inconnu ou absent de la manche) est refusée, avec un test dans `BackupMapperTest`. Une règle plus stricte ne doit pas rendre illisible une ancienne sauvegarde.
- [ ] **Écrans** : saisie, correction, détail, et ce qui s'affiche quand la donnée manque (parties d'avant).
- [ ] **Confidentialité** : nouveau type de donnée, autorisation ou accès à Internet : [PRIVACY.md](../PRIVACY.md), en français et en anglais, avec sa date.
- [ ] **Tests** : `MigrationTest`, `<Jeu>MapperTest`, `<Jeu>RepositoryTest`, `BackupMapperTest`. Erreurs volontaires à essayer : donnée non écrite, non relue, absente du fichier, perdue par la copie.
