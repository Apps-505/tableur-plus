# Changelog

Toutes les évolutions notables du projet. Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/), versions : [SemVer](https://semver.org/lang/fr/).

## [Non publié]

## [0.6.0] - 2026-12-30

### Ajouté

- **Skull King** : mises, plis et bonus saisis à chaque manche, scores calculés, manche de départage à égalité. Quatre variantes : bonus gardés si la mise est ratée, Kraken, Baleine blanche et Butin. Statistiques, séries et quatre succès. Un compteur déjà nommé « Skull King » est gardé, mais un nouveau ne peut plus prendre ce nom. Une sauvegarde faite avec cette version n'est pas lue par les versions précédentes.
- « À propos » : l'app est indépendante des éditeurs des jeux.
- **Compteurs** : pour tout jeu qui n'a pas ses écrans, un compteur à créer depuis « Nouvelle partie » : nom, icône, plus grand ou plus petit total, fin au score, au nombre de manches ou à la main. Scores négatifs permis. Statistiques, séries et classement propres à chacun. Une sauvegarde faite avec cette version n'est pas lue par les versions précédentes.
- Papayoo : le Score exact est expliqué à la fin de la manche, avant de la valider, et dans le tableau : « Score exact : 350 → 175 ».
- Succès : 21 à obtenir, communs à tous les jeux ou propres au Papayoo, au Skyjo et au Skull King. Affichés dans les statistiques d'un joueur, sur leur page et dans la partie qui les a fait obtenir. Les parties déjà jouées comptent.
- Papayoo : variante « Vengeance ». Rendre le Papayoo à qui l'a donné, à une manche suivante, lui coûte 20 points de plus (réglable). Vengeances possibles affichées dans la partie, et deux statistiques de plus. Une sauvegarde faite avec cette version n'est pas lue par les versions précédentes.
- Classement des joueurs, depuis l'onglet Joueurs : podium et tableau, par jeu, sur toutes les années ou la seule année en cours, au pourcentage ou au nombre de victoires.
- « Rejouer » : nouvelle partie avec les joueurs, les réglages et les séries d'une partie terminée, depuis la partie, l'accueil ou l'historique.
- Partie terminée : « Accueil » y revient directement.
- Skyjo : « Dupliquer » en bas d'une partie en cours, comme au Papayoo.
- Saisie des points et des paris : la touche Entrée passe à la case du joueur suivant, et valide le score proposé au Papayoo. Au Skyjo, avec un vrai clavier, elle s'arrêtait sur le bouton « + ».
- Papayoo : rappel des règles en haut de la partie, pour revoir les points des cartes, la cible, l'écart de la manche et les variantes actives.
- Politique de confidentialité ([`PRIVACY.md`](PRIVACY.md)), ouverte depuis « À propos ».
- Statistiques comparées des joueurs d'une partie : victoires, places et moyenne par manche, côte à côte.
- Réglages : « Signaler un problème », par e-mail ou sur GitHub, avec la version et l'appareil déjà remplis.
- Version web, en construction : l'application dans le navigateur, installable et utilisable hors ligne. Sauvegarde dans un fichier : automatique dans Chrome et Edge, proposée dans la partie terminée ailleurs. Installation, protection des données et nouvelle version annoncées dans l'application.

### Modifié

- Historique : la recherche affiche « Nom », pour laisser la place à quatre icônes de jeux.
- « Nouvelle partie » : l'icône de chaque jeu est au-dessus de son nom.
- Historique : le texte de la recherche n'est plus coupé sur un téléphone étroit.
- Fenêtres à une seule case (cible libre, nouveau joueur, nouvelle série) : le clavier s'ouvre tout de suite et Entrée valide.
- Choix côte à côte, lignes à cocher et catégories d'icônes plus faciles à toucher.
- Textes : « app » partout ; « Terminer la partie » et « Autre… » dans tous les jeux ; bouton rouge « Effacer et enregistrer » quand une modification efface le début de la manche ; « Annuler » reste visible en ajoutant des parties à une série.
- Historique vide, statistiques d'un joueur sans partie : une illustration et le bouton « Nouvelle partie », comme pour les succès.
- « Modifier la partie » (Papayoo) : la cible se choisit parmi 250, 350, 500 ou « Autre… », comme dans « Nouvelle partie ».
- Fin de manche : le joueur se choisit partout par une case avec son icône (« Qui a fermé ? », « Qui a ramassé… », mode « Détail »). Les choix sélectionnés sont en bleu canard, dont la couleur du Papayoo ; l'orange reste à l'action principale.
- En haut d'une partie, moins d'icônes : toucher l'icône du jeu, avec son « ? », ouvre les règles, et le stylo modifie la partie. La dernière manche se corrige avec « Manche … Corriger », à gauche du bouton de la manche suivante, et se supprime depuis la page de correction. La flèche d'annulation disparaît.
- Toutes les pages : flèche de retour alignée sur le bord des cartes, et titres de même taille.
- Fin de manche : tant que la manche ne peut pas être validée, un message nomme les joueurs sans score ou dit ce qui est à corriger, dans tous les jeux.
- Skyjo, rappel des règles : un trait et le titre « Variantes » séparent les règles de base des variantes, comme au Papayoo.
- Partie en cours : « Lancer la manche » (Papayoo) et « Saisir la manche » (Skyjo) sont en haut, sous le titre.
- Graphe de progression : toute la largeur de la carte, et un tiers plus haut.
- Version web : nouvelle adresse, `sans-rancune.pages.dev`. Les parties restent à l'ancienne adresse : y exporter une sauvegarde, puis l'importer.
- Android : nouvel identifiant, `com.apps505.sansrancune`. L'application s'installe à côté de « Tableur Plus » sans reprendre ses parties : y exporter une sauvegarde, puis l'importer (voir le guide).
- L'application s'appelle **Sans rancune** et a un nouveau logo : une carte couronnée fait un clin d'œil à une carte triste. Le logo est aussi à gauche du nom, sur l'accueil. Version à une seule couleur pour les icônes à thème d'Android.
- Accueil : la dernière partie utilisée reste en haut une fois terminée, avec son gagnant. La dernière partie en cours est toujours dans « Dernières parties ».
- Historique et séries : « Détails » remplace « Ouvrir » sur une partie terminée. Dans l'historique, les boutons ont des icônes.
- Partie terminée : « Statistiques », « Reprendre » et « Dupliquer » sont en cases dessous.
- Nouvelle partie : la question du premier donneur est bien visible, et le bouton du bas dit ce qui manque au lieu d'être grisé.
- Papayoo, fin de manche : le dernier score proposé se distingue d'un score saisi (contour pointillé, « Score à valider », bouton ✓).

### Corrigé

- Tableau des manches à huit joueurs, sur un petit téléphone : un nom comme « Hugo » n'est plus coupé sur deux lignes.
- Papayoo : un joueur à 40 points ne peut plus être désigné à la fois pour le Papayoo et le Payoo 1, qui font 41 points ensemble. Les parties et les sauvegardes d'avant ne changent pas.
- Skyjo : « Moi d'abord », sans effet à deux joueurs, n'y est plus rappelé.
- Skyjo : un score impossible, comme 150, est signalé comme tel. Avant, le message disait qu'il manquait un score.
- Android : une sauvegarde coupée au milieu (application arrêtée, stockage plein) ne fait plus perdre la sauvegarde précédente.
- Version web : l'adresse d'une partie supprimée ou inconnue ramène à l'accueil. Avant, la page restait vide, sans retour.
- Papayoo : supprimer la dernière manche annule la variante Pari ajoutée après elle, et efface maintenant les paris déjà saisis. Avant, ils restaient sans être affichés et la manche ne pouvait plus être validée. Les parties et les sauvegardes déjà bloquées ainsi se débloquent seules.
- Skyjo : Survie activée pour la suite, puis dernière manche corrigée avec un total au-delà de la limite : la partie s'arrête, et peut être reprise avec une limite plus haute. Avant, le joueur continuait au-delà de la limite.
- Papayoo : un pari ou les points d'une variante hors limites, ou vides, sont signalés et bloquent le bouton. Avant, l'ancien nombre était gardé sans le dire.
- Papayoo, téléphone couché : dans la fenêtre du choix de la cible, « Autre » est de nouveau accessible.
- Petit téléphone : la date dans le titre d'une partie n'est plus coupée, le titre passe sur deux lignes.
- Statistiques : corriger une partie terminée ne la déplace plus parmi les 5 dernières places. Elle y reste à la date de sa fin.
- Papayoo : supprimer la dernière manche annule aussi la cible modifiée après elle. Avant, la nouvelle cible restait, sans trace dans le tableau.
- Valider une manche ou modifier une partie : si l'enregistrement échoue, un message le dit et la saisie reste à l'écran. Avant, rien ne se passait.
- Version web, Safari : « Nouvelle version disponible » ne s'affiche plus à tort à la première visite.
- Version web : une page rechargée ou ouverte une seconde fois pendant la toute première installation profite aussitôt de la version hors ligne. Avant, elle dépendait du réseau et n'annonçait pas les nouvelles versions, jusqu'à la prochaine ouverture.
- Version web : « Recharger » ouvre toujours la nouvelle version, et les textes ne deviennent plus illisibles quand une nouvelle version arrive pendant l'utilisation.
- Toute autre action qui échoue (créer, copier, terminer ou supprimer une partie, série, joueur, thème) affiche un message au lieu de fermer l'application.

### Projet

- Base au schéma 9 : tables des compteurs (8), puis du Skull King (9).
- Nom, icône et statistiques d'une partie séparés des écrans de son jeu, pour les compteurs ([ADR 0016](docs/adr/0016-jeu-affiche.md)). Aucun changement visible.
- Liste à suivre pour ajouter un succès, et liste « Un jeu » complétée après l'essai d'un jeu, d'une variante et d'un succès fictifs ([AJOUTER.md](docs/AJOUTER.md)).
- Succès : la liste des succès comptés d'une partie à l'autre se remplit toute seule, au lieu d'être tenue à la main. Aucun changement visible.
- Sens du score lu dans chaque partie, et non plus supposé par les séries, les statistiques et les succès communs, pour les jeux où le plus grand score gagne ([ADR 0015](docs/adr/0015-sens-du-score.md)). Aucun changement visible.
- Tests : une variante ajoutée au catalogue, puis oubliée dans le contrôle d'impact, l'aperçu de la saisie ou les interrupteurs, fait échouer un test.
- Tests : un jeu ajouté dont un écran, une adresse web, un ViewModel, la ligne « Série », la copie d'une partie finie ou un contrôle du projet est oublié fait échouer un test. Même chose pour un écran de saisie où la bannière « Nouvelle version disponible » s'afficherait.
- Tests : un succès impossible à obtenir, ou rattaché au mauvais jeu, fait échouer un test.
- Tests : un champ ajouté à la sauvegarde sans décider si la version du fichier change fait échouer un test.
- Tests : `./gradlew :domain:pitest`, à la demande, introduit des erreurs dans les règles et liste celles qu'aucun test ne voit (Pitest, licence Apache 2.0).
- Tests des règles : chaque côté d'une condition compte dans la couverture minimale (90 % des branches, en plus des lignes). Cas ajoutés : changements déjà joués, joueurs partis, cible modifiée deux fois, saisies incomplètes.
- Test de chaque variante dans la base et la sauvegarde : une variante ajoutée puis oubliée le fait échouer.
- Tests : un enregistrement interrompu à n'importe quelle ligne ne laisse rien d'écrit à moitié, pour les deux jeux, les sauvegardes et les séries.
- Sauvegarde : une donnée nouvelle dont un score dépend augmentera la version du fichier ([ADR 0010](docs/adr/0010-version-sauvegarde.md)). Le format actuel ne change pas.
- Fenêtre du rappel des règles et bouton « ? » du Skyjo mis en commun, pour servir à d'autres jeux. Aucun changement visible.
- Listes à suivre pour ajouter un jeu, une variante ou une donnée enregistrée : `docs/AJOUTER.md`. Réorganisation et nouveauté jamais dans la même PR ; erreurs volontaires pour vérifier les tests.
- Lecture commune des parties : un seul endroit réunit les jeux pour les écrans communs et la sauvegarde, et un jeu oublié ne compile pas. Aucun changement de comportement.
- Filet de sécurité : sauvegardes d'exemple figées, une partie entière de chaque jeu jouée par les tests, et tests des règles, de la sauvegarde et de la base qui manquaient.
- Trois étapes prévues avant le prochain jeu, homogénéité des pages, code des variantes, ajout de jeux, de variantes et de succès. Le compteur libre passe avant Skull King : `docs/PROPOSITIONS.md`.
- Travaux préalables et décisions du propriétaire sur la partie terminée, les victoires et les parties dupliquées : `docs/PROPOSITIONS.md`.
- Essais sur téléphones simulés : une partie de chaque jeu dans Chrome et dans l'application sur Android, essai court de Safari avant une publication.
- Essais sur téléphones simulés : un appui sur un volet attend la fin de son ouverture, et chaque joueur ajouté est vérifié. Avant, un téléphone simulé lent perdait parfois un appui.
- Un test pour chaque ViewModel, échec de l'enregistrement compris.
- Tests : valeurs limites ajoutées, dont un éliminé pile sur la nouvelle limite au Skyjo et une partie reprise à la plus petite cible possible au Papayoo.
- Interfaces des dépôts dans le module `domain` : un écran n'utilise plus la couche `data`, sans changement de comportement. Contrôlé par la CI (`verifier-robustesse`).
- Tests : un refus attendu l'est pour la bonne raison, là où plusieurs vérifications peuvent refuser.
- Modèle de PR : un bug corrigé vient avec un test qui échouait avant la correction (fichier commun).
- Tests : scores de dix combinaisons de variantes, calculés à la main (Score exact avec Pari, Coup double avec Survie…).
- Tests : contrôle d'impact entre variantes, sur toutes leurs combinaisons : scores égaux à un second calcul écrit d'après les règles, paires de variantes liées déclarées, aperçu de la saisie égal au score enregistré.
- Papayoo et Skyjo : catalogue des variantes de chaque jeu dans `domain`, et Score exact dans son propre fichier, sans changement de comportement ([ADR 0014](docs/adr/0014-catalogue-des-variantes.md)). Une variante oubliée dans un écran ne compile plus.
- Fonctionnalités retenues, dans l'ordre, et idées gardées : `docs/PROPOSITIONS.md`.
- CI : construction et test du site dans un job à part de sa mise en ligne, pour pouvoir l'exiger avant une fusion sans dépendre de Cloudflare.
- Agents : le hook de rappel leur donne aussi la stratégie de test commune (`regles/tests.md`) ; `docs/AJOUTER.md` y renvoie au lieu de la répéter.
- Agents : le hook de rappel leur donne aussi les règles communes sur les variantes d'un jeu (`regles/variantes.md`), à vérifier avant de coder ; `docs/AJOUTER.md` y renvoie.
- Agents : le hook de rappel leur donne aussi les règles de design (`regles/design.md`, `regles/pages.md`) quand ils touchent à un écran, un widget, un texte ou une image (fichier commun).
- Agents : le hook de rappel cite [AJOUTER.md](docs/AJOUTER.md) et donne les règles des variantes dès qu'ils touchent aux règles, aux réglages, à la liste des jeux ou aux succès (fichier commun).

## [0.5.0] - 2026-12-27

### Ajouté

- Séries : plusieurs parties d'un même jeu sous un nom, avec leur cumul, en total ou en moyenne. Choix dans « Nouvelle partie », dans l'historique ou depuis la série, y compris pour des parties déjà jouées. Les séries sont dans la sauvegarde.
- Skyjo, variante « Moi d'abord » : les deux voisins de celui qui commence jouent la deuxième place, qui donne le sens de rotation.

### Modifié

- Skyjo : les boutons « − » et « + » autour du score remplacent le bouton « ± » ; le résultat s'affiche sous le nom.
- Historique : le détail d'une partie montre un joueur par ligne, avec sa barre vers la limite ou la cible.

### Corrigé

- Téléphone étroit : les noms des joueurs et la recherche de l'historique ne sont plus coupés.
- Skyjo : les explications d'un score (« Fermeture réussie »…) s'affichent sous la ligne du joueur, sur toute la largeur.

### Projet

- Schéma 6 de la base : tables des séries.
- Code propre à un jeu : nom du jeu dans toutes les classes, fonctions et constantes publiques, même secondaires. Contrôlé par la CI (`verifier-decoupage`).
- Fenêtres des joueurs et tests des parties de Papayoo découpés en fichiers de moins de 300 lignes, sans changement de comportement.
- Agents : le hook de rappel des règles leur donne aussi les pièges connus du code (fichier commun).

## [0.4.0] - 2026-12-26

Première version d'essai, Android seulement.

### Ajouté

- Joueurs communs à tous les jeux : liste, ajout, changement de nom et d'icône, suppression d'un joueur sans partie.
- Barre du bas : Accueil, Historique et Joueurs.
- Accueil : partie en cours et trois dernières parties, sans défilement si la place le permet.
- Historique commun à tous les jeux : recherche par joueur, filtres par jeu et par avancement, scores à déplier, ouverture et copie.
- Suppression d'une partie depuis son écran, après confirmation. Les manches reprises par une copie y restent comptées.
- Statistiques d'un joueur, en touchant son nom : victoires et places tous jeux confondus, puis détail et répartition des scores par jeu.
- Liste des joueurs : nombre de victoires.
- Menu ⋮ de l'accueil : thème, sauvegarde et « À propos ».
- Sauvegarde de tous les joueurs et de toutes les parties : automatique à chaque fin de partie, export, partage, import par fusion ou remplacement, rappel après 30 jours, restauration au premier lancement (ADR 0004).
- « Nouvelle partie » : à partir de la dernière partie ou de réglages vierges.
- Papayoo : manches, paris, saisie rapide ou détaillée, graphe, modification en cours de partie, reprise et copie. Seule la dernière manche peut être corrigée.
- Skyjo : modes Classique, Skyjobar et Survie, variantes, saisie avec explication des résultats, kit de secours, rappel des règles, modification en cours de partie, reprise et copie.

### Projet

- Socle technique : modules `domain`, `shared` et `app`, CI, thème provisoire, textes français et anglais (ADR 0001).
- Base commune à tous les jeux, schéma version 1 (ADR 0002).
- Papayoo : règles de calcul et enregistrement des parties, schéma version 2.
- Skyjo : règles de calcul et enregistrement des parties, schéma version 3.
- Réglages de la sauvegarde, schéma version 4.
- Morceaux d'écran communs aux deux jeux (graphe, classement, tableau, joueurs à table).
- Fichiers propres à un jeu : nom du jeu dans le nom du fichier et de sa classe principale, plus d'homonymes.
- Boutons communs à tous les écrans (ADR 0003).
- Publication par une Release GitHub (APK joints).
- Fonctions Compose limitées à moins de 100 lignes, vérifié par detekt (`detektCompose`).

[Non publié]: https://github.com/Apps-505/tableur-plus/compare/v0.6.0...HEAD
[0.6.0]: https://github.com/Apps-505/tableur-plus/compare/v0.5.0...v0.6.0
[0.5.0]: https://github.com/Apps-505/tableur-plus/compare/v0.4.0...v0.5.0
[0.4.0]: https://github.com/Apps-505/tableur-plus/releases/tag/v0.4.0
