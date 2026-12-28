package com.leclaude.tableurplus.domain.papayoo.model

import com.leclaude.tableurplus.domain.model.PlayerId

/**
 * Ce qui a été saisi à la fin d'une manche.
 *
 * @property trickPoints points des plis de chaque joueur (Payoos et Papayoo ramassés), avant bonus et paris.
 * @property papayooSuit couleur tirée au dé, si elle a été saisie.
 * @property papayooHolder joueur qui a ramassé le Papayoo, si connu ; obligatoire avec la variante « Vengeance ».
 * @property payooOneHolder joueur qui a ramassé le Payoo 1 ; obligatoire avec la variante « Payoo 1 bonus ».
 * @property bets annonces des joueurs qui ont parié, en points.
 * @property papayooGiver joueur qui a joué le Papayoo, lui-même s'il l'a ramassé ; obligatoire avec « Vengeance ».
 */
data class PapayooRoundInput(
    val trickPoints: Map<PlayerId, Int>,
    val papayooSuit: PapayooSuit? = null,
    val papayooHolder: PlayerId? = null,
    val payooOneHolder: PlayerId? = null,
    val bets: Map<PlayerId, Int> = emptyMap(),
    val papayooGiver: PlayerId? = null,
)
