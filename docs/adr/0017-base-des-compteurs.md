# 0017. Base des compteurs

- Statut : Acceptée
- Date : 2026-12-30

## Contexte

Un compteur (Belote, Tarot…) est créé par l'utilisateur et sert à plusieurs parties. Il doit être modifiable sans fausser les parties jouées, et ses séries ne doivent jamais se mélanger à celles d'un autre compteur, dont le sens du score peut être contraire.

## Décision

- **Un seul type de partie**, `counter`, dans `games`, et des tables `counter_*` d'après l'[ADR 0002](0002-base-commune.md). La partie désigne son compteur ; nom, icône et sens se lisent chez lui, donc un changement se voit partout.
- **Sens du score gardé par le compteur seul**, et refusé par le dépôt dès qu'une partie l'utilise. **La fin est copiée dans la partie** : changer celle du compteur ne touche pas les parties commencées.
- **Changement de fin en cours de partie** dans les tables communes `setup_changes`, complétées par `counter_setup_changes`, comme pour les autres jeux. `setup_change_players` reste vide : les joueurs d'un compteur ne changent pas.
- **`series.counter_id`** : compteur de la série, 0 pour les autres jeux, dans l'index unique avec le type et le nom. Pas `null` : pour SQLite, deux `null` diffèrent, et le nom d'une série de Skyjo ne serait plus unique.
- **Un compteur utilisé ne peut pas être supprimé**, ni par le dépôt, ni par la base (`RESTRICT`).

## Conséquences

- La migration vers le schéma 8 reconstruit la table `series`, car son index change ; ses lignes et leurs parties sont gardées.
- `GameType` n'a pas encore ce type : l'historique, les statistiques et la sauvegarde ignorent ces parties, que l'appli ne permet pas encore de créer. Il viendra avec les écrans et la sauvegarde.
- Alternatives écartées : un type de partie par compteur (types inconnus du code, contraires aux `when` sans `else`) ; les réglages du compteur copiés dans chaque partie (nom et icône à réécrire partout).
