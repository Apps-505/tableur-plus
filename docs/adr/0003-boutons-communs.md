# 0003. Boutons communs à tous les écrans

- Statut : Acceptée, complétée par [0011](0011-rejouer.md) (partie terminée, icônes)
- Date : 2026-12-26

## Contexte

papayo-reloaded a harmonisé ses boutons après un inventaire : quatre hauteurs, quatre arrondis, « Supprimer » pas toujours en rouge ([son ADR 0029](https://github.com/Apps-505/papayo-reloaded/blob/main/docs/adr/0029-boutons-communs.md)). Les écrans repris ici avaient les mêmes écarts.

## Décision

Les boutons viennent de `ui/components/Buttons.kt` ; un écran n'utilise pas `Button` ni `OutlinedButton` directement.

| Bouton | Usage | Apparence |
|---|---|---|
| `MainButton` | Action principale de l'écran, une seule par écran : Nouvelle partie, Lancer la manche, Valider la manche | Orange, 56 dp de haut au moins, arrondi 16 dp, toute la largeur |
| `ActionButton` | Action la plus utile d'une carte, d'un volet ou d'un message : Reprendre, Terminé, Enregistrer | Bleu canard, 48 dp, arrondi 12 dp |
| `SecondaryButton` | Autre action possible : Dupliquer, Terminer la partie, Nouveau joueur, Annuler dans un volet | Contour, 48 dp, arrondi 12 dp |
| `DestructiveTextButton` | Action qui supprime des données pour de bon | Texte rouge |
| `TextButton` (Material) | Autres boutons d'une fenêtre, action facultative d'une carte | Texte bleu canard |

Emplacement :

- **Formulaire** : actions en dernier, l'une sous l'autre.
- **Partie en cours** : la manche suivante en haut, sous le titre (demande du propriétaire, 2026-12-27 ; avant, en bas au Papayoo et sous le classement au Skyjo) ; les autres actions en dernier, l'une sous l'autre.
- **« Nouvelle partie »** : « Commencer la partie » reste visible en bas de l'écran. Tant qu'il manque un choix, un bouton bleu canard de même taille le remplace et y mène. Seul bouton fixe, voulu par le propriétaire.
- **Partie terminée** : « Nouvelle partie » en bouton principal sous le classement, puis « Statistiques », « Reprendre » et « Dupliquer » en trois cases à icône (`ActionTile`, comme la sauvegarde dans les réglages).
- **Carte** : actions en bas ; la plus utile à gauche. **Fenêtre et volet** : « Annuler » avant l'action.

Une action qui efface des données demande une confirmation.

## Conséquences

- L'apparence d'un type de bouton se change à un seul endroit, pour Android et le web, et pour tous les jeux.
- Un nouvel écran choisit un bouton dans le tableau ; un besoin non couvert complète cette fiche.
- Les choix ressemblant à des boutons (cible, couleur du Papayoo, Payoos) ne sont pas concernés : leurs couleurs viennent de `ChoiceColors`, et un joueur se choisit avec `PlayerTiles`. Le stylo a son composant, `PenButton`.
