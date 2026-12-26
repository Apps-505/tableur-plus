# 0001. Une seule appli pour le Papayoo et le Skyjo

- Statut : Acceptée
- Date : 2026-12-26

## Contexte

papayo-reloaded et skyjobar ont la même architecture et une grande part de code identique, copiée de l'un à l'autre. Chaque appli a son propre stockage : les joueurs et l'historique ne peuvent pas être partagés.

## Décision

- Nouvelle appli, dans un nouveau repo. Les deux anciennes ne reçoivent plus que des corrections de défauts, puis seront archivées.
- Même base technique et mêmes versions d'outils que skyjobar, le plus récent des deux.
- Les moteurs de calcul des deux jeux restent séparés. Seuls les joueurs, l'historique, les réglages et la sauvegarde sont communs.
- Pas de reprise des anciennes sauvegardes : elles ne contiennent que des parties de test.
- Nom `tableur-plus` et identifiant `com.leclaude.tableurplus` **provisoires**, choisis par le propriétaire.

## Conséquences

- L'identifiant changera une fois, avec le nom officiel : Android y verra une autre appli. Il faudra réinstaller et importer une sauvegarde. Ce changement doit précéder toute publication sur le Play Store.
- Alternative écartée : faire évoluer papayo-reloaded, qui aurait gardé son identifiant.
