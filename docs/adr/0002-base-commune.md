# 0002. Base commune à tous les jeux

- Statut : Acceptée
- Date : 2026-12-26

## Contexte

Il faut une seule liste de joueurs et un seul historique, alors que les réglages et les scores des deux jeux n'ont rien en commun.

## Décision

- **Tables communes** pour ce qui existe dans tous les jeux : joueurs, parties, places, manches, changements en cours de partie. `games.type` indique le jeu, par un code qui ne change jamais.
- **Tables propres à un jeu** pour le reste, préfixées par son nom. Elles sont ajoutées avec le jeu, chacune par une migration.
- **Unicité des noms par une clé** (`name_key`) calculée en Kotlin. La comparaison sans majuscules de SQLite ignore les lettres accentuées et laisserait créer « Élodie » et « élodie ».

## Conséquences

- L'historique se lit en une requête, et un nouveau jeu ne modifie pas les tables existantes.
- La base ne garantit pas seule qu'une partie de Papayoo a ses lignes `papayoo_*` : c'est le dépôt qui écrit le tout en une transaction.
- Alternatives écartées : deux jeux de tables complets (historique et sauvegarde en double) ; scores en texte libre (plus de contrôle par la base).
