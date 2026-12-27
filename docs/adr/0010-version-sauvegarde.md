# 0010. Version de la sauvegarde quand une donnée change un score

- Statut : Acceptée. Complète [0004](0004-sauvegarde-json.md)
- Date : 2026-12-27

## Contexte

L'[ADR 0004](0004-sauvegarde-json.md) garde la version du format quand un champ facultatif est ajouté. Une appli plus ancienne ignore ce champ sans le dire. Si un score en dépend, elle relit la partie avec un score faux : avec la variante « Vengeance » du Papayoo, 20 points seraient oubliés.

## Décision

- Champ facultatif dont dépend un score : la version du format est incrémentée. Une appli plus ancienne refuse le fichier et demande la mise à jour.
- Champ facultatif sans effet sur un score, comme les séries : version gardée.
- Le reste de l'ADR 0004 ne change pas.

## Conséquences

- Une nouvelle variante qui touche au score incrémente la version, même si son réglage a une valeur par défaut.
- Un fichier enregistré par une appli à jour n'est plus lisible par une appli plus ancienne, même s'il ne contient aucune partie concernée.
- Les anciens fichiers restent lisibles par la nouvelle appli.
- Alternative écartée : garder la version, avec un score faux et sans avertissement.
