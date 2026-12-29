# 0012. Succès calculés, jamais enregistrés

- Statut : Acceptée
- Date : 2026-12-29

## Contexte

Les succès (REGLES.md, § 7) portent sur toutes les parties d'un joueur, quel que soit le jeu. Une partie peut être corrigée, reprise, dupliquée, supprimée ou importée après coup.

## Décision

- **Calcul à chaque lecture**, dans `domain`, à partir de `AllGamesRepository` ([ADR 0009](0009-lecture-commune.md)). Ni table, ni champ dans la sauvegarde.
- `PlayerAchievements` parcourt les parties terminées, de la plus ancienne à la plus récente, et note à quelle partie chaque palier est atteint. L'écran d'une partie lit le même calcul que la page du joueur : ils ne peuvent pas se contredire.
- `GameCourse` décrit une partie sans son jeu : places après chaque manche et scores finaux. Les succès communs ne lisent que lui. Chaque jeu fournit le sien et ses propres succès, par un `when` sans `else`.
- **Icônes** : Fluent Emoji quand un dessin convient. Le propriétaire a demandé des images qui n'y sont pas (tapis de jeu, couteau suisse, gant de boxe…) : elles sont dessinées pour l'application, dans le même style, à partir de `tools/player-icons/achievements`.

## Conséquences

- Les parties déjà jouées comptent dès la mise à jour, et une règle corrigée s'applique partout sans migration.
- Un succès peut disparaître avec la partie qui l'a donné. Le propriétaire l'accepte.
- Tout l'historique est relu à chaque affichage, comme pour les statistiques et le classement.
- `GameCourse` suppose que le plus petit score gagne, comme le reste du code commun ([AJOUTER.md](../AJOUTER.md#un-jeu)).
- Écarté : enregistrer chaque succès à la fin d'une partie. Il aurait fallu une table, une nouvelle version de la sauvegarde, et tout recalculer à chaque correction, suppression ou import.
