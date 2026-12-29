# 0013. Pages homogènes

- Statut : Acceptée
- Date : 2026-12-29

## Contexte

Avant d'ajouter un jeu, toutes les pages ont été comparées : même élément placé ou dessiné différemment selon le jeu, orange employé pour des choix, fenêtres sans touche Entrée, zones d'appui trop petites, cartes aux arrondis variables.

## Décision

Les règles valables pour toutes les applis sont dans les règles communes ([`regles/pages.md`](https://github.com/Apps-505/standards/blob/main/regles/pages.md)) ; celles propres à cette app, dans [REGLES.md](../REGLES.md), § 4 et 5. Chaque élément commun a un seul composant, dans `ui/components` ou `feature/game` :

| Élément | Composant |
|---|---|
| En-tête d'une page | `ScreenHeader` ; d'une partie : `GameHeader`, dont l'icône ouvre les règles |
| Corriger ou supprimer la dernière manche | `RoundButtons`, `DeleteRoundButton` |
| Ce qui empêche de valider une manche | `EntryIssue` |
| Désigner un joueur | `PlayerTiles` |
| Couleurs d'un choix | `ChoiceColors` |
| Nombre à taper dans une fenêtre | `SoleNumberField` ; autre case unique : `rememberOpeningFocus` |
| Page sans contenu | `EmptyPage` |

**Cartes** : pour une nouvelle page, ou une page que l'on modifie.

| Carte | Arrondi | Marge intérieure | Titre |
|---|---|---|---|
| Carte d'une page | 18 dp | 16 dp | `SectionTitle` |
| Ligne d'une liste à toucher ou à cocher | 14 dp | 14 dp | `titleSmall` |

## Conséquences

- Un nouveau jeu réutilise ces composants : ses pages ressemblent aux autres sans effort.
- Les cartes existantes ne sont pas toutes reprises : le gain est faible et le changement touche presque toutes les captures. Elles le sont quand leur page change.
- Écartés : l'icône d'annulation en haut d'une partie, confondue avec la modification ; le choix d'un joueur par son nom seul ; l'orange pour les choix.
