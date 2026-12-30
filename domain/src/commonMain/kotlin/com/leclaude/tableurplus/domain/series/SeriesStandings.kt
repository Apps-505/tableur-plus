package com.leclaude.tableurplus.domain.series

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder

/**
 * Partie d'une série, quel que soit le jeu.
 *
 * @property scores totaux des joueurs présents à la fin ; un joueur parti en cours de partie n'y figure pas.
 * @property order sens du score, le même pour toutes les parties d'une série.
 */
data class SeriesGame(
    val id: Long,
    val finished: Boolean,
    val scores: Map<PlayerId, Int>,
    val winners: Set<PlayerId>,
    val order: ScoreOrder,
)

/**
 * Cumul d'un joueur sur les parties terminées qu'il a jouées.
 *
 * @property place rang ; null pour un joueur absent d'une partie, ou tant qu'aucune partie n'est terminée.
 */
data class SeriesStanding(val player: PlayerId, val total: Int, val gamesPlayed: Int, val place: Int?) {
    /** Moyenne par partie ; null sans partie terminée. */
    val average: Double? get() = if (gamesPlayed == 0) null else total.toDouble() / gamesPlayed
}

/**
 * Classement d'une série : le meilleur cumul est en tête, d'après le sens du score. Une partie en cours ne compte pas
 * encore.
 *
 * @property gamesCounted nombre de parties terminées.
 * @property ranking joueurs présents à toutes les parties terminées.
 * @property absent joueurs absents d'une partie terminée au moins, hors classement.
 */
data class SeriesStandings(
    val gamesCounted: Int,
    val ranking: List<SeriesStanding>,
    val absent: List<SeriesStanding>,
) {
    /** Joueurs en tête ; vide tant qu'aucune partie n'est terminée. */
    val leaders: List<PlayerId> get() = ranking.filter { it.place == 1 }.map { it.player }

    companion object {
        fun of(games: List<SeriesGame>): SeriesStandings {
            val counted = games.filter { it.finished }
            val order = games.firstOrNull()?.order ?: ScoreOrder.LOWEST_WINS
            val bestFirst = compareBy<SeriesStanding, Int>(order.bestFirst()) { it.total }
            val players = games.flatMap { it.scores.keys }.distinct()
            val sums = players.map { player ->
                val scores = counted.mapNotNull { it.scores[player] }
                SeriesStanding(player, scores.sum(), scores.size, place = null)
            }
            val (present, absent) = sums.partition { it.gamesPlayed == counted.size }
            return SeriesStandings(
                gamesCounted = counted.size,
                ranking = if (counted.isEmpty()) present else ranked(present, bestFirst),
                absent = absent.sortedWith(compareByDescending<SeriesStanding> { it.gamesPlayed }.then(bestFirst)),
            )
        }

        /** Les ex æquo partagent leur place et la suivante est sautée (1, 1, 3). */
        private fun ranked(standings: List<SeriesStanding>, bestFirst: Comparator<SeriesStanding>) = standings
            .sortedWith(bestFirst)
            .map { standing -> standing.copy(place = 1 + standings.count { bestFirst.compare(it, standing) < 0 }) }
    }
}
