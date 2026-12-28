# 0011. « Rejouer » et boutons d'une partie terminée

- Statut : Acceptée
- Date : 2026-12-28

## Contexte

« Nouvelle partie », sur une partie terminée, reprenait déjà ses joueurs et ses réglages, sans le dire. Rien ne le proposait depuis l'accueil ni l'historique. Le propriétaire a choisi le libellé, la place et les icônes sur des images à 360 dp.

Cette fiche complète l'[ADR 0003](0003-boutons-communs.md) et y remplace la ligne « Partie terminée ».

## Décision

« Rejouer » ouvre « Nouvelle partie » avec le jeu, les joueurs, les réglages et les séries d'une partie terminée. Même mot partout.

| Écran | Boutons |
|---|---|
| Partie terminée | « Accueil » à gauche (un tiers), « Rejouer » à droite (deux tiers, orange, avec icône), puis « Statistiques », « Reprendre » et « Dupliquer » en cases |
| Accueil, dernière partie terminée | Dans la carte, « Rejouer » (bleu canard) puis « Détails » (contour). « Nouvelle partie » reste l'action principale, en orange |
| Historique, partie terminée | « Rejouer » (bleu canard) et « Détails », puis « Dupliquer » et ses séries |
| Historique, partie en cours | « Ouvrir » (bleu canard) et « Dupliquer », puis ses séries |
| Série, partie dépliée | « Détails » si elle est terminée, sinon « Ouvrir » (bleu canard), puis « Retirer » |

- **`MainSideButton`** : nouveau bouton, seulement à gauche d'un `MainButton` et sur la même ligne. Contour, texte sans icône, 56 dp de haut au moins, arrondi 16 dp.
- **Icônes facultatives** dans `ActionButton` et `SecondaryButton` : 20 dp, marges réduites pour que deux boutons tiennent côte à côte à 360 dp. Une action garde la même icône partout.
- **« Détails »** ouvre une partie terminée ; **« Ouvrir »**, une partie en cours, qu'on ouvre pour jouer.
- **Plusieurs gagnants** sur l'accueil : leur texte est plus petit, pour que la partie en cours tienne encore dans « Dernières parties » sur un petit téléphone.
- « Accueil » ferme les écrans ouverts depuis l'accueil : Retour quitte alors l'appli, comme depuis l'accueil.

## Conséquences

- L'action principale n'occupe plus toute la largeur sur une partie terminée : seule exception.
- L'accueil montre la dernière partie utilisée, même terminée. La dernière partie en cours reste toujours dans « Dernières parties », sinon elle disparaîtrait de l'accueil après quelques parties terminées.
- Écartés : « Rejouer » en orange sur l'accueil (il aurait pris la place de « Nouvelle partie »), les scores de tous les joueurs dans la carte d'une partie terminée (plus de place pour les dernières parties sur un petit téléphone) et « Statistiques » dans l'historique (la page porte sur toutes les parties des joueurs, pas sur celle-ci).
