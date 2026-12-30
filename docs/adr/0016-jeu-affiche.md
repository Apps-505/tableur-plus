# 0016. Le jeu affiché n'est pas toujours un jeu qui a ses écrans

- Statut : Acceptée
- Date : 2026-12-30

## Contexte

`PlayableGame` servait à deux choses : dire quels écrans ouvrir, et donner le nom, l'icône et les statistiques d'une partie. Pour le Papayoo et le Skyjo, c'est la même. Le compteur libre a un seul jeu d'écrans pour plusieurs jeux (Belote, Tarot…), chacun avec son nom, son icône et ses statistiques, créés par l'utilisateur.

## Décision

- `ShownGame` (`ui/games`) est le jeu tel qu'une partie le montre : `title()`, icône (`GameIcon`), et `key`, stable, pour les adresses et l'état gardé d'un écran. Il désigne ses écrans par `playable`.
- `PlayableGame` en est un cas. Le compteur libre en ajoutera un autre ; l'interface est scellée, et l'icône oubliée ne compile pas.
- **`ShownGame`** : partie dans une liste, en-tête d'une partie, série, statistiques, classement.
- **`PlayableGame`** : ouvrir ou copier une partie, « Nouvelle partie », filtre de l'historique (une seule icône pour tous les compteurs, choix du propriétaire), succès propres à un jeu.

## Conséquences

- Aucun changement pour le Papayoo et le Skyjo, ni dans les adresses de la version web : leur `key` est le nom qui y était déjà.
- Les calculs de `domain` distinguent encore les jeux par `GameType`. Les séries, le classement et les succès communs seront séparés par compteur avec sa base.
- Écarté : un `PlayableGame` qui ne serait plus une énumération. Les `when` sans `else`, qui signalent un jeu oublié, auraient disparu.
