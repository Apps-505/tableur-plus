# Logo de Sans rancune

Dessin original : la carte gagnante, couronnée, fait un clin d'œil à la carte triste. Aucun élément repris d'un jeu.

| Fichier | Usage |
|---|---|
| `sans-rancune.svg` | Source en couleurs, au format de l'icône Android (108 × 108, dessin dans le cercle central de 66) |
| `sans-rancune-monochrome.svg` | Une seule couleur, visages et contours découpés : icônes à thème d'Android |

Couleurs : fond `#0B5568`, carte triste `#7FD1AE`, carte gagnante `#FFFFFF`, couronne `#F2A33A`.

Dessin modifié : mettre à jour `ic_launcher_foreground.xml` et `ic_launcher_monochrome.xml` (`app/src/main/res/drawable`), `app_logo.xml` (accueil, dans les ressources de `shared`), puis les icônes du site (`web/src/wasmJsMain/resources/icons`). Celles-ci cadrent la zone centrale de 72, ou de 82 pour les icônes `maskable`, que le téléphone découpe davantage.
