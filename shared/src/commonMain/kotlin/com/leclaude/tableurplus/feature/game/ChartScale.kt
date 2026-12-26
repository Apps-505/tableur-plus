package com.leclaude.tableurplus.feature.game

import kotlinx.coroutines.flow.filterNotNull
import kotlin.Boolean
import kotlin.Int
import kotlin.collections.List
import kotlin.math.ceil

/**
 * Échelle verticale du graphe de progression (docs/REGLES.md, « Graphe de progression »). La limite est la
 * cible du Papayoo ou la limite du Skyjo ; null dans une partie en nombre de manches, sans limite à montrer.
 *
 * Par défaut, le haut du cadre est le plus haut score atteint dans la partie, avec une marge de 10 % ;
 * le zoom arrière montre la limite. Quand le plus haut score atteint 80 % de la limite (ou n'est pas positif),
 * la vue montre directement la limite et le bouton de zoom est masqué.
 */
object ChartScale {
    private const val HEADROOM = 1.1
    private const val CLOSE_TO_LIMIT = 0.8

    /** Plus haut point de toutes les courbes (joueurs partis compris). */
    fun highest(series: List<ScoreSeries>): Int = series.flatMap { it.points.filterNotNull() }.maxOrNull() ?: 0

    /** Vrai si les deux vues diffèrent assez pour proposer le bouton de zoom. */
    fun zoomAvailable(highest: Int, limit: Int?): Boolean =
        limit != null && highest > 0 && highest < limit * CLOSE_TO_LIMIT

    /** La limite est dans le cadre : vue demandée, ou seule vue possible. */
    fun showsLimit(highest: Int, limit: Int?, wantsLimit: Boolean): Boolean =
        limit != null && (wantsLimit || !zoomAvailable(highest, limit))

    /** Haut du cadre. */
    fun top(highest: Int, limit: Int?, wantsLimit: Boolean): Int = if (showsLimit(highest, limit, wantsLimit)) {
        maxOf(limit ?: 0, highest)
    } else {
        ceil(highest * HEADROOM).toInt().coerceAtLeast(1)
    }
}
