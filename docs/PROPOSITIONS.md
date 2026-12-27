# Propositions

Fonctionnalités retenues mais pas encore développées, puis idées gardées pour plus tard. Une règle ne s'applique qu'une fois écrite dans [REGLES.md](REGLES.md), avec son développement : l'étape est alors retirée d'ici.

Idées tirées en partie d'Ardoise, de Qui mène ? et de Mauvais joueurs. Leurs licences ne permettent d'en reprendre ni le code, ni les textes, ni les dessins.

## Retenu, dans l'ordre

La complexité est relative. Les points encore ouverts sont à trancher avec le propriétaire au début de l'étape, puis les listes d'[AJOUTER.md](AJOUTER.md) sont à suivre.

| Étape | Fonctionnalité | Complexité |
|---|---|---|
| 1 | Rappel des règles du Papayoo | Petite |
| 2 | Rejouer | Petite |
| 3 | Classement des joueurs | Petite à moyenne |
| 4 | Papayoo : variante « Vengeance » | Moyenne |
| 5 | Succès à déverrouiller | Moyenne |
| 6 | Skull King | Grande |
| 7 | Compteur libre paramétrable | Grande |

### Travaux préalables

Avant l'étape 1. Chacun dans sa PR, sans changement visible.

| Travail | Contenu | État |
|---|---|---|
| A. Filet de sécurité | Sauvegardes d'exemple figées, une partie entière par jeu jouée par les tests, tests manquants | Fait |
| B. Lecture commune des parties | Un seul endroit réunit les jeux ; un jeu oublié ne compile pas. Les moteurs de calcul restent séparés | Fait |
| C. Cadre écrit | [Listes à suivre](AJOUTER.md) pour ajouter un jeu, une variante ou une donnée. Réorganisation et nouveauté jamais dans la même PR | Fait |
| D. Outils de compilation | Environnement « tableur-plus » des sessions cloud | Fait |

### 1. Rappel des règles du Papayoo

Un « ? » comme au Skyjo : points des cartes, cible, écart de la manche, et seulement les variantes actives de la partie.

### 2. Rejouer

- Même libellé partout, « Rejouer », y compris sur une partie terminée, où il remplace « Nouvelle partie ». Il ouvre « Nouvelle partie » avec les joueurs, les réglages et les séries de la partie.
- **Accueil** : si la dernière partie utilisée est terminée, elle est affichée avec « Rejouer ». Une partie plus ancienne encore en cours reste dans « Dernières parties ».
- **Historique** : « Rejouer » dans le détail d'une partie terminée.
- **Partie terminée** : « Rejouer » avec une icône de flèches en cercle en plus du texte, dans le style des autres icônes de l'appli. « Accueil », plus petit, à sa gauche sur la même ligne.

### 3. Classement des joueurs

- Troisième vue des mêmes statistiques, après celles d'un joueur et celles des joueurs d'une partie : bouton en haut de l'onglet Joueurs, tableau de la comparaison étendu à tous les joueurs.
- Minimum de 5 parties terminées ; en dessous, un joueur est affiché à part, sans rang.
- Périodes « Toujours » et « Cette année ».
- Une victoire est datée de la fin de la partie ; une correction ultérieure ne la déplace plus. Vaut aussi pour les succès et les places aux 5 dernières parties.
- Une partie dupliquée puis terminée compte comme victoire, dans les statistiques et le classement.

### 4. Papayoo : variante « Vengeance »

- **Donner** : jouer le Papayoo (la carte à 40 points) dans un pli ramassé par un autre.
- La victime se venge en donnant à son tour le Papayoo à ce joueur, à une manche suivante : il prend alors 20 points de plus.
- Possible jusqu'à la fin de la partie, une seule fois par Papayoo reçu. Une vengeance ne peut pas être vengée.
- Les plis font toujours 250 : les 20 points s'ajoutent après.
- **Demande** : saisir qui a donné le Papayoo, ce qui n'est pas enregistré aujourd'hui (base et sauvegarde), et un calcul de manche qui connaît les manches d'avant.
- **À décider** : effet sur les paris et le Grand Chelem, départ d'un joueur, Papayoo gardé par celui qui le joue.

### 5. Succès à déverrouiller

- Communs à tous les jeux, et propres à chaque jeu. Un succès est acquis à un joueur, sur toutes ses parties.
- Le récapitulatif d'une partie terminée affiche les succès qu'elle a fait obtenir.
- Calculés à partir de l'historique, jamais enregistrés : les parties déjà jouées comptent, et supprimer une partie peut en retirer un.
- Une partie dupliquée puis terminée ne donne pas de succès.
- **À décider** : la liste, les noms et les seuils.

### 6. Skull King

- Règles de base, avec un seul total de bonus par joueur et par manche. Extensions plus tard.
- Premier jeu où le plus grand score gagne : séries, meilleure manche, moyennes et graphe supposent aujourd'hui l'inverse.
- **À décider** : règles à vérifier dans le livret du propriétaire.

### 7. Compteur libre paramétrable

- Pour tout jeu sans écrans à lui : nom, sens du score, fin de partie (score, nombre de manches ou à la main), scores négatifs.
- **À décider** : réglages exacts, compteurs gardés et proposés de nouveau, statistiques et séries propres à chaque compteur.

## Idées gardées

Non retenues pour l'instant. Les plus utiles d'abord.

| Idée | Complexité | Intérêt | Ce que ça touche | Risques | Avis |
|---|---|---|---|---|---|
| Écran gardé allumé pendant une partie | Petite | Fort : le téléphone reste sur la table | Écrans de partie et de saisie, code propre à Android et au web | Batterie ; un navigateur peut refuser | À reprendre en premier |
| Partager le résultat en image | Moyenne | Fort | Carte de résultat commune, création de l'image propre à chaque plateforme | Partage depuis Safari à essayer | Après les succès, pour les y inclure |
| Faits marquants d'une partie (remontée, victoire serrée, Papayoo pris plusieurs fois) | Moyenne | Moyen | Un calcul par jeu, une carte commune | Répète en partie les succès | Remplacés par les succès, choix du propriétaire |
| Archiver un joueur | Moyenne | Moyen, croît avec les joueurs de passage | Table des joueurs, migration, sauvegarde, listes | Nom déjà pris par un joueur archivé | Quand la liste devient longue |
| Face-à-face et séries de victoires | Petite à moyenne | Moyen | Calculs communs, écran des statistiques | Peu parlant sous 3 à 5 parties communes | Après le classement |
| Corriger n'importe quelle manche | Moyenne à grande | Moyen | Règles, dépôts et écrans des deux jeux | Change la suite : fin, éliminations, kits, vengeances | Déconseillé tant que le besoin est rare |
| Export vers un tableur | Petite à moyenne | Faible | Création d'un fichier, partage | Format à maintenir pour chaque jeu | Seulement si l'usage existe |
| Autres jeux prêts à jouer | Grande, par jeu | Variable | Moteur, écrans, tables et sauvegarde | Entretien qui grandit | Jeu par jeu, après le compteur libre |
| Suivre la partie sur plusieurs téléphones | Grande | Fort pour les grandes tables | Serveur, synchronisation, conflits de saisie | Coût, données personnelles, fin du « tout hors ligne » | Déconseillé |
| Amis ou groupes en ligne | Grande | Faible | Serveur, comptes, invitations | Les mêmes | Déconseillé |
| Jeux joués sur les téléphones | Grande | Faible | Un jeu complet, avec un serveur | Hors du périmètre | Déconseillé |
