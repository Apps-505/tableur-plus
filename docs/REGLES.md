# Règles fonctionnelles

Référence vivante des règles appliquées par l'application ; ce fichier fait foi. Il est complété à chaque étape : les règles du Papayoo et du Skyjo arrivent avec les étapes 2 et 3.

## 1. Périmètre

- Application qui **compte les points** de deux jeux : Papayoo et Skyjo. D'autres jeux pourront s'ajouter ; rien n'est développé pour eux.
- Un seul téléphone pour toute la table. Android 12 minimum, puis version web installable. Fonctionne hors ligne.
- Une seule liste de joueurs et un seul historique, tous jeux confondus.
- Les sauvegardes de papayo-reloaded et de skyjobar ne sont pas reprises.

## 2. Joueurs

- Un joueur est commun à tous les jeux.
- **Nom** : obligatoire et unique. Les espaces autour sont retirés, ceux en double aussi. Les majuscules ne comptent pas, même accentuées : « Élodie » et « élodie » sont le même nom. Les accents comptent : « Lea » et « Léa » sont deux joueurs.
- **Renommer** : mêmes règles qu'à l'ajout ; un joueur peut reprendre son propre nom pour changer une majuscule. Ses parties et ses statistiques le suivent.
- Deux joueurs ne peuvent pas être fusionnés.
- **Ordre** : alphabétique, sans tenir compte des majuscules ni des accents.
- **Supprimer** : possible seulement pour un joueur qui n'a aucune partie, par exemple après une erreur d'ajout. Une partie rejointe en cours de route compte. La suppression se fait dans la modification du joueur et demande une confirmation.
- **Liste des joueurs** : icône, nom, nombre de parties et de victoires, tous jeux confondus. Toucher un joueur ouvre ses statistiques ; le crayon ouvre la modification du nom et de l'icône. Tant que les statistiques n'existent pas (étape 4), toucher un joueur ouvre aussi la modification et les victoires ne sont pas affichées.

### Icônes

- Chaque joueur a une icône, affichée dans sa pastille partout dans l'appli : animaux, plantes et objets de Fluent Emoji (Microsoft).
- **À la création** : une icône est tirée au hasard parmi celles qu'aucun joueur n'a ; si toutes sont prises, parmi toutes. Elle peut être changée avant de valider.
- **Ensuite** : dans la modification du joueur, on en choisit une autre, même déjà prise. Toucher la pastille ouvre toutes les icônes. Recherche par nom ou mot-clé, en français ou en anglais.

## 3. Accueil

- L'accueil propose la dernière partie utilisée, tous jeux confondus.
- Le jeu se choisit à « Nouvelle partie ».

### Partie en cours

- En-tête : icône et nom du jeu, sans zone de couleur différente.
- Joueurs en liste verticale, par ordre alphabétique, avec leur icône, leur nom en gras, une barre de progression vers la cible et leur score. L'ordre alphabétique ne vaut que pour l'accueil.
- **Trois premiers** : numéro 1, 2 ou 3 sur l'icône du joueur.
  - Égalité : même numéro, puis on saute le rang suivant (1, 1, 3).
  - Partie à 2 ou 3 joueurs : seul le premier rang est indiqué.
  - Partie sans manche : aucun numéro.
- Sous les joueurs : date de la dernière sauvegarde et cible.

### Dernières parties

- À gauche : l'icône du jeu, sans son nom.
- Première ligne : « Camille en tête » si la partie est en cours, « Paul a gagné » si elle est terminée, « Inès et Sam ont gagné » en cas d'égalité, « Pas encore de manche » si aucune manche n'est jouée.
- À droite : « En cours », ou l'icône du ou des gagnants.
- Puis le nombre de joueurs et de manches, et la date.

### Dates

| Ancienneté | Affichage |
|---|---|
| Le jour même | « Aujourd'hui à 14 h 05 » |
| La veille | « Hier à 22 h 40 » |
| Moins de 7 jours | « Mardi à 21 h 15 » |
| 7 jours ou plus | « Samedi 12 décembre » |
| Année précédente, 7 jours ou plus | « Samedi 12 décembre 2026 » |

## 4. Navigation

- Barre du bas : Accueil, Historique, Joueurs. L'onglet Historique apparaîtra avec son écran (étape 4).

## 5. Prévu après la fusion

- Papayoo : seule la dernière manche pourra être corrigée, comme au Skyjo.
- Skyjo : la saisie d'une manche non validée sera gardée, comme au Papayoo.
