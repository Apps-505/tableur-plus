# 0006. Version web sur Cloudflare Pages

- Statut : Acceptée
- Date : 2026-12-27

## Contexte

L'appli doit aussi servir sur iPhone et sur ordinateur, sans App Store et sans réseau. papayo-reloaded et skyjobar ont chacune une version web éprouvée.

## Décision

- **Module `web`** repris de ces deux applis : même interface Compose en WebAssembly, base SQLite dans le navigateur, site installable et complet hors ligne.
- **Hébergement sur Cloudflare Pages**, comme elles : il permet les en-têtes que la base exige (`_headers`), ce que GitHub Pages ne permet pas.
- **Adresse provisoire** `tableur-plus.pages.dev`, en attendant le nom officiel ; remplacée par `sans-rancune.pages.dev` ([0008](0008-nom-et-identifiant.md)).
- **Trois adresses** : principale pour une Release normale, une de test pour `main`, une par PR. Une version d'essai ne va pas sur l'adresse principale.
- **Base impossible à ouvrir : l'appli reste fermée**, car rien de ce qui serait saisi ne serait enregistré.

## Conséquences

- Les données restent liées à l'adresse et au navigateur : changer d'adresse ou d'appareil passe par une sauvegarde.
- Les versions des paquets npm sont figées dans `kotlin-js-store/`.
- Sans les secrets Cloudflare, le site est construit et testé, mais pas mis en ligne.
- Alternative écartée : attendre le nom officiel, ce qui retarderait les essais sur iPhone.
