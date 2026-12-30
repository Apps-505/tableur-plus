package com.leclaude.tableurplus.domain.stats

/**
 * Tranches de la répartition des scores de manche.
 *
 * @property upperBounds bornes hautes incluses, croissantes ; la dernière tranche, en plus, n'a pas de borne haute.
 * @property step écart entre deux scores possibles.
 */
class RoundBins(private val upperBounds: List<Int>, private val step: Int = 1) {
    /** Tranches, dans l'ordre : (borne basse, borne haute), incluses ; null : pas de borne. */
    val ranges: List<Pair<Int?, Int?>> =
        (listOf<Int?>(null) + upperBounds.map { it + step }).zip(upperBounds + listOf<Int?>(null))

    /** Nombre de scores dans chaque tranche de [ranges]. */
    fun count(scores: List<Int>): List<Int> = ranges.map { (low, high) ->
        scores.count { (low == null || it >= low) && (high == null || it <= high) }
    }
}
