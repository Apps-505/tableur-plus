# 0015. Le sens du score vient de la partie

- Statut : Acceptée
- Date : 2026-12-30

## Contexte

Au Papayoo et au Skyjo, le plus petit score gagne, et le code commun le supposait partout : séries, meilleure et pire manche, moyennes comparées, succès « Au buzzer ». Un essai avec un jeu fictif où le plus grand gagne (61, 60 et 20 points) mettait en tête de la série le joueur à 20 points, et aucun test ne le signalait. Les ADR [0009](0009-lecture-commune.md) et [0012](0012-succes.md) laissaient ce point ouvert. Le compteur libre et Skull King en ont besoin.

## Décision

- `ScoreOrder` (`domain/model`) dit quel score est le meilleur. Le code commun ne compare plus deux scores que par lui.
- **Il vient de chaque partie** : `SavedGame.scoreOrder`, à remplir pour compiler. Pas de `PlayableGame` ni de `GameType` : le compteur libre aura un sens par compteur.
- Le classement d'une partie reste une règle de son jeu (`<Jeu>Ranking`), hors du code commun.
- Le graphe et la barre de progression n'en dépendent pas : ils montrent un score et une limite, à éviter ou à atteindre.

## Conséquences

- Aucun changement pour le Papayoo et le Skyjo.
- Les parties d'une même série, comme les statistiques d'un joueur à un jeu, doivent avoir le même sens. C'est vrai tant qu'un jeu n'en a qu'un ; le compteur libre devra les séparer par compteur.
- Les textes de l'application qui citent le sens (règles d'un jeu) restent propres à chaque jeu.
- Écarté : un réglage dans chaque écran, ou un score négatif enregistré à la place du vrai.
