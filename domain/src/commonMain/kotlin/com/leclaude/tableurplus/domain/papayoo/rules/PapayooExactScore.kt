package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId

/** Total divisé par deux (variante « Score exact ») : [from], pile sur la cible, devient [to]. */
data class PapayooHalving(val from: Int, val to: Int)

/** Variante « Score exact » (docs/REGLES.md, « Papayoo ») : le moteur la vérifie en dernier, sur le total. */
object PapayooExactScore {

    private const val HALF = 2

    /** Nouveau total, la moitié arrondie en dessous, de chaque joueur de [totals] tombé pile sur [target]. */
    fun corrections(totals: Map<PlayerId, Int>, target: Int): Map<PlayerId, Int> =
        totals.filterValues { it == target }.mapValues { target.floorDiv(HALF) }
}
