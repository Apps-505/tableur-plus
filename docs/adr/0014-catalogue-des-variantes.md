# 0014. Un catalogue de variantes par jeu, et leur contrôle d'impact

- Statut : Acceptée
- Date : 2026-12-29

## Contexte

Avant d'ajouter des variantes et des jeux, le propriétaire a demandé de revoir leur code : code par variante, prise en compte dans le calcul, effets d'une variante sur une autre. L'analyse a montré :

- que la liste des variantes était dans les écrans, et qu'une variante oubliée pouvait compiler ;
- que l'ordre du calcul était juste, mais que 6 erreurs d'ordre ou de combinaison sur 32 n'étaient vues par aucun test ;
- deux défauts dans des combinaisons rares, corrigés avant cette décision.

## Décision

**Code**

- Un catalogue par jeu dans `domain/<jeu>/model` (`PapayooVariant`, `SkyjoVariant`) : nom des variantes, ordre d'affichage, et lesquelles sont actives. Tout `when` sur un catalogue s'écrit sans `else` : une variante oubliée ne compile pas. Textes et descriptions restent dans `shared`.
- Une variante qui garde une mémoire, ou dépasse une vingtaine de lignes, a son fichier de fonctions pures dans `rules` (`PapayooRevenge`). Le Score exact, sorti du moteur, a aussi le sien.
- L'ordre du calcul est écrit à un seul endroit, dans le moteur du jeu (`<Jeu>RoundScorer` pour une manche, `<Jeu>GameEngine` pour la partie).
- Les réglages (`PapayooVariants`, `SkyjoVariants`), la base et les sauvegardes ne changent pas.

**Tests**

- Un second calcul par jeu, écrit d'après [REGLES.md](../REGLES.md) sans le moteur, comparé sur toutes les combinaisons de variantes.
- Les paires de variantes qui changent l'effet l'une de l'autre sont déclarées : une autre paire fait échouer le test.
- Chaque réglage a son entrée au catalogue, sinon un test échoue.

Marche à suivre : [AJOUTER.md](../AJOUTER.md), « Une variante » ; raisonnement à mener avant de coder : règles communes, [§ 13](https://github.com/Apps-505/standards/blob/main/regles/variantes.md).

## Conséquences

- Ajouter une variante demande d'écrire sa règle deux fois, dans le moteur et dans le second calcul. C'est voulu : une même erreur a peu de chances d'être faite deux fois.
- Écarté : laisser le code tel quel et n'ajouter que des tests ; les oublis dans les écrans resteraient invisibles.
- Écarté : une classe par variante, appelée tour à tour par un moteur générique. L'ordre serait dispersé, et la plupart des variantes tiennent en une ligne.
- Écarté : un catalogue ou un moteur commun aux deux jeux ; leurs calculs restent séparés.
