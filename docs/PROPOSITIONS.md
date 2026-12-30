# Propositions

Fonctionnalités retenues mais pas encore développées, puis idées gardées pour plus tard. Une règle ne s'applique qu'une fois écrite dans [REGLES.md](REGLES.md), avec son développement : l'étape est alors retirée d'ici.

Idées tirées en partie d'Ardoise, de Qui mène ? et de Mauvais joueurs. Leurs licences ne permettent d'en reprendre ni le code, ni les textes, ni les dessins.

## Retenu, dans l'ordre

La complexité est relative. Les points encore ouverts sont à trancher avec le propriétaire au début de l'étape, puis les listes d'[AJOUTER.md](AJOUTER.md) sont à suivre.

| Étape | Fonctionnalité | Complexité |
|---|---|---|
| 10 | Skull King | Grande |

### Travaux préalables

Avant la première étape. Chacun dans sa PR, sans changement visible.

| Travail | Contenu | État |
|---|---|---|
| A. Filet de sécurité | Sauvegardes d'exemple figées, une partie entière par jeu jouée par les tests, tests manquants | Fait |
| B. Lecture commune des parties | Un seul endroit réunit les jeux ; un jeu oublié ne compile pas. Les moteurs de calcul restent séparés | Fait |
| C. Cadre écrit | [Listes à suivre](AJOUTER.md) pour ajouter un jeu, une variante, un succès ou une donnée. Réorganisation et nouveauté jamais dans la même PR | Fait |
| D. Outils de compilation | Environnement « tableur-plus » des sessions cloud | Fait |

### 10. Skull King

En cours : règles de base écrites et calculées ([REGLES.md](REGLES.md#12-skull-king)). Le jeu sera proposé dans l'app à la dernière PR.

| PR | Contenu | État |
|---|---|---|
| 1 | Règles et calcul de base | Fait |
| 2 | Variantes | À faire |
| 3 | Base et dépôt | À faire |
| 4 | Nouvelle partie, mises, fin de manche | À faire |
| 5 | Écran d'une partie, rappel des règles | À faire |
| 6 | Mise en service : choix du jeu, historique, sauvegarde, statistiques, séries, succès, « À propos », guide, téléphones simulés | À faire |

Décidé avec le propriétaire le 2026-12-30, à écrire dans `REGLES.md` avec chaque PR :

- **Variantes**, désactivées au départ et fixées pour toute la partie : bonus gardé si la mise est ratée ; Kraken et Baleine blanche, avec une case à cocher si un pli est détruit ; Butin, 20 points pour chacun des deux alliés si leurs deux mises sont réussies, ajoutés à la main au total des bonus, et non proposé à 2 joueurs.
- **Saisie** : les mises sur une page, puis les plis et les bonus sur une autre. Donneur et premier joueur affichés.
- **Statistiques** : mises réussies, mises à zéro réussies sur tentées, bonus moyen par manche ; répartition −50 et moins, −40 à −10, 0 à 30, 40 à 60, 70 à 100, 110 et plus.
- **Succès** : Passager clandestin / Stowaway (mise à zéro réussie avec 8 cartes ou plus), Métronome / Metronome (5 mises réussies de suite dans une partie), Pactole / Jackpot (60 points de bonus ou plus en une manche), Naufrage / Shipwreck (80 points perdus ou plus en une manche). « Au buzzer » : 10 points d'avance, puisque tous les scores sont des multiples de 10.
- **Contrôle du découpage** : ajouter `skullking` à la liste des jeux avec `GameType` (`GameFilesTest`) ; d'ici là, le lancer à la main avec ce nom.
- **Icône** : une carte noire avec une ancre, devant une carte jaune avec une pièce d'or au centre.
- **Historique** : quatre icônes à côté de la recherche, dont le texte devient « Nom ».
- **Nom** : gardé, avec une phrase dans « À propos » disant que l'app est indépendante des éditeurs des trois jeux. Un compteur déjà nommé « Skull King » est gardé, et les anciennes sauvegardes restent lisibles.
- **Plus tard** : variantes ou joueurs changés en cours de partie, score Rascal, autres nombres de cartes, pouvoirs des pirates.

## Idées gardées

Non retenues pour l'instant. Les plus utiles d'abord.

| Idée | Complexité | Intérêt | Ce que ça touche | Risques | Avis |
|---|---|---|---|---|---|
| Compteurs : équipes, donneur, modèles prêts, plusieurs conditions de fin, joueurs modifiés en cours de partie, répartition des scores | Moyenne, chacun | Variable | Règles, tables, sauvegarde et écrans des compteurs | Un réglage de plus à chaque création | Remis à plus tard par le propriétaire le 2026-12-30 |
| Écran gardé allumé pendant une partie | Petite | Fort : le téléphone reste sur la table | Écrans de partie et de saisie, code propre à Android et au web | Batterie ; un navigateur peut refuser | À reprendre en premier |
| Partager le résultat en image | Moyenne | Fort | Carte de résultat commune, création de l'image propre à chaque plateforme | Partage depuis Safari à essayer | Après les succès, pour les y inclure |
| Faits marquants d'une partie (remontée, victoire serrée, Papayoo pris plusieurs fois) | Moyenne | Moyen | Un calcul par jeu, une carte commune | Répète en partie les succès | Remplacés par les succès, choix du propriétaire |
| Archiver un joueur | Moyenne | Moyen, croît avec les joueurs de passage | Table des joueurs, migration, sauvegarde, listes | Nom déjà pris par un joueur archivé | Quand la liste devient longue |
| Face-à-face et séries de victoires | Petite à moyenne | Moyen | Calculs communs, écran des statistiques | Peu parlant sous 3 à 5 parties communes | Après le classement |
| Corriger n'importe quelle manche | Moyenne à grande | Moyen | Règles, dépôts et écrans des deux jeux | Change la suite : fin, éliminations, kits, vengeances | Déconseillé tant que le besoin est rare |
| Export vers un tableur | Petite à moyenne | Faible | Création d'un fichier, partage | Format à maintenir pour chaque jeu | Seulement si l'usage existe |
| Autres jeux prêts à jouer | Grande, par jeu | Variable | Moteur, écrans, tables et sauvegarde | Entretien qui grandit | Jeu par jeu |
| Suivre la partie sur plusieurs téléphones | Grande | Fort pour les grandes tables | Serveur, synchronisation, conflits de saisie | Coût, données personnelles, fin du « tout hors ligne » | Déconseillé |
| Amis ou groupes en ligne | Grande | Faible | Serveur, comptes, invitations | Les mêmes | Déconseillé |
| Jeux joués sur les téléphones | Grande | Faible | Un jeu complet, avec un serveur | Hors du périmètre | Déconseillé |
