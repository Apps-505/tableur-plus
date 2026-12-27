# 0009. Lecture commune des parties

- Statut : Acceptée
- Date : 2026-12-27

## Contexte

Onze ViewModels réunissaient eux-mêmes les parties du Papayoo et du Skyjo, et la sauvegarde aussi. Avec un jeu de plus, un oubli à un seul endroit serait passé inaperçu : parties absentes d'un classement, ou pire, d'une sauvegarde.

## Décision

- **`SavedGame`** (`domain/games`), interface scellée : une partie de n'importe quel jeu. Elle donne ce que tous ont en commun (jeu, dates, joueurs) et contient la partie du jeu, sans en reprendre les règles.
- **`AllGamesRepository`** : seule lecture de toutes les parties pour les écrans communs. Elle s'appuie sur le dépôt de chaque jeu.
- **Un jeu oublié ne compile pas** : la lecture parcourt `GameType` avec un `when` sans `else`, et chaque conversion (résumé, statistiques, écrans, sauvegarde) fait de même sur `SavedGame`, `GameType` ou `PlayableGame`.
- **Moteurs séparés** : les règles, les calculs et le dépôt de chaque jeu ne changent pas. Les écrans d'un jeu gardent son dépôt.
- **Sauvegarde** : elle lit la base dans sa propre transaction, sans passer par `AllGamesRepository`, mais avec le même `SavedGame` et la même garantie. Format inchangé.

## Conséquences

- Ajouter un jeu commence par `GameType` ; le compilateur donne ensuite la liste des endroits à compléter.
- Ce que le compilateur ne voit pas : la version du format de sauvegarde, à incrémenter, et un `else` ajouté plus tard, à refuser.
- Le sens du score (le plus petit gagne) n'est pas traité ici : il le sera avec Skull King.
- Alternatives écartées : une classe avec une liste par jeu (une liste oubliée compile) ; une interface commune portée directement par la partie de chaque jeu (Kotlin ne vérifie les `when` que si l'interface est scellée, donc dans le même paquet que tous les jeux) ; un résumé enregistré en base (données en double, à garder à jour).
