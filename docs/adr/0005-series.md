# 0005. Séries de parties

- Statut : Acceptée
- Date : 2026-12-27

## Contexte

Il faut cumuler les scores de plusieurs parties sous un nom (« Réveillon »), y compris de parties déjà jouées, et une partie peut compter dans plusieurs cumuls.

## Décision

- **Tables communes** `series` et `series_games` : une partie peut être dans plusieurs séries, toutes de son jeu. Le dépôt refuse de mélanger les jeux, dont les points ne se comparent pas.
- **Cumul calculé à l'affichage** (`SeriesStandings`, dans `domain`), jamais enregistré : corriger ou reprendre une partie le met à jour sans rien réécrire.
- **Pas de série vide** : elle disparaît avec sa dernière partie, car aucun écran ne la montrerait.
- **Sauvegarde** : champ facultatif `series`, sans changer la version du format ; un fichier plus ancien reste lisible. À l'import, une série rejoint celle de même nom.

## Conséquences

- Un nouveau jeu a des séries sans rien ajouter à la base.
- Une version antérieure de l'appli accepte un fichier qui contient des séries, mais les ignore.
- Alternatives écartées : un nom sur chaque partie (pas de cumul, une seule série par partie) ; un regroupement automatique par jour et par joueurs (ni choisi, ni nommé).
