# 0007. Essais sur téléphones simulés

- Statut : Acceptée
- Date : 2026-12-27

## Contexte

Le test de fumée ouvre le site dans Chrome sur ordinateur, sans jouer. Les défauts propres à un téléphone (clavier, appuis, sélecteur de fichiers, affichage coupé, Safari) lui échappent. papayo-reloaded et skyjobar ont déjà mis au point ces essais ([ADR 0024](https://github.com/Apps-505/papayo-reloaded/blob/main/docs/adr/0024-essais-sur-telephones-simules.md) et [ADR 0030](https://github.com/Apps-505/papayo-reloaded/blob/main/docs/adr/0030-test-safari-minimal.md) de papayo-reloaded).

## Décision

- Reprendre leurs pilotes dans `web/smoke/phones`, lancés à la demande par `phones.yml`. La lecture de l'écran et les gestes (`screen.mjs`) sont séparés du scénario (`scenario.mjs`).
- **Android** (Chrome et l'appli) : une partie de Papayoo, ses statistiques, une partie de Skyjo, puis un redémarrage. Dans Chrome, en plus : rechargement pendant une saisie et perte du réseau. Dans l'appli, en plus : la sauvegarde automatique écrit un vrai fichier.
- **Safari**, sur iPhone simulé et sur Mac : ouverture et ajout de trois joueurs seulement. Avant une publication (case « Avant publication »).
- **Quand** : avant de fusionner une PR qui touche la base, les sauvegardes, le code propre au web ou une dépendance majeure, et avant chaque publication.

## Conséquences

- Les textes de l'appli servent de repères : un texte modifié dans un écran joué demande d'adapter le scénario. `node run.mjs local` le vérifie en moins de deux minutes, dans Chrome sur ordinateur.
- Non couvert : Safari au-delà de l'ajout de joueurs, l'installation sur l'écran d'accueil, un vrai téléphone. À vérifier à la main avant une publication (`README.md`).
- Le simulateur d'iPhone et les Mac ARM manquent parfois : une relance, puis continuer en le signalant au propriétaire. Un essai en échec, lui, bloque.
