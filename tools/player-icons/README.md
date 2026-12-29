# Icônes de joueurs

Génère, à partir de [Fluent Emoji](https://github.com/microsoft/fluentui-emoji) (Microsoft, licence MIT), style **Flat** :

- `shared/src/commonMain/composeResources/drawable/icon_*.xml` : une image vectorielle par emoji des groupes Unicode
  « Animals & Nature » (animaux et plantes) et « Objects » ;
- `shared/src/commonMain/kotlin/com/leclaude/tableurplus/ui/icons/PlayerIconCatalog.kt` : catalogue
  (identifiant, catégorie, nom français et anglais, mots-clés de recherche), d'après
  [emojibase-data](https://github.com/milesj/emojibase) (licence MIT).

L'identifiant d'une icône (`dog_face`) est enregistré avec le joueur : **ne jamais renommer ni retirer une icône**
(les joueurs et les sauvegardes existants la référencent).

```bash
git clone --depth 1 --filter=blob:none --sparse https://github.com/microsoft/fluentui-emoji.git /tmp/fluentui-emoji
git -C /tmp/fluentui-emoji sparse-checkout set --no-cone '/assets/*/metadata.json' '/assets/*/Flat/*'
cd tools/player-icons && npm ci && node generate.mjs /tmp/fluentui-emoji
```

## Icônes des succès

`achievements/*.svg` contient les icônes des succès absentes du catalogue : dessinées pour l'application dans le style de
Fluent Emoji, sauf la poire et les médailles, qui en viennent (médailles sans leur chiffre). `buzzer.svg` simplifie une
image fournie par le propriétaire. `achievements.mjs` en fait
`shared/src/commonMain/composeResources/drawable/achievement_*.xml` :

```bash
cd tools/player-icons && npm ci && node achievements.mjs
```
