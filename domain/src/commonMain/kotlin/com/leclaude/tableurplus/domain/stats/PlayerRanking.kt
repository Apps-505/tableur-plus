package com.leclaude.tableurplus.domain.stats

import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.PlayerId

/** Ce qui départage d'abord les joueurs : part ou nombre de victoires. */
enum class RankingSort { SHARE, WINS }

/** Parties terminées d'un joueur ; il en a au moins une. */
data class PlayerRecord(val player: PlayerId, val games: Int, val wins: Int, val averagePlace: Double) {
    // Deux fractions égales (1/3 et 2/6) donnent le même Double : l'égalité est exacte.
    val winShare: Double get() = wins.toDouble() / games
}

/** Joueur classé ; les ex æquo ont la même place, la suivante est sautée. */
data class RankedRecord(val place: Int, val record: PlayerRecord)

/**
 * Classement des joueurs sur leurs parties terminées (docs/REGLES.md, § 7).
 *
 * @property ranked joueurs ayant au moins [MIN_GAMES] parties, du premier au dernier.
 * @property unranked joueurs qui en ont moins, sans ordre particulier.
 */
data class PlayerRanking(val ranked: List<RankedRecord>, val unranked: List<PlayerRecord>) {

    /** Premier du classement, ou premiers ex æquo ; vide si personne n'est classé. */
    val leaders: Set<PlayerId> get() = ranked.filter { it.place == 1 }.map { it.record.player }.toSet()

    companion object {
        const val MIN_GAMES = 5

        /** Meilleure part de victoires, puis meilleure place moyenne. */
        private val byShare = compareByDescending<PlayerRecord> { it.winShare }.thenBy { it.averagePlace }

        /** Plus de victoires, puis comme [byShare]. */
        private val byWins = compareByDescending<PlayerRecord> { it.wins }.then(byShare)

        /**
         * [game] : jeu compté, null pour tous. [since] : ne compte que les parties finies à cette date ou après, null
         * pour toutes. Un joueur parti avant la fin d'une partie n'y a pas de place : elle ne compte pas pour lui.
         */
        fun of(
            games: List<SavedGame>,
            sort: RankingSort,
            game: PlayedGame? = null,
            since: Long? = null,
        ): PlayerRanking {
            val order = when (sort) {
                RankingSort.SHARE -> byShare
                RankingSort.WINS -> byWins
            }
            val (enough, few) = games
                .filter { game == null || it.played == game }
                .filter { isCounted(it, since) }
                .flatMap { it.places.entries }
                .groupBy({ it.key }, { it.value })
                .map { (player, places) ->
                    PlayerRecord(player, places.size, wins = places.count { it == 1 }, averagePlace = places.average())
                }
                .partition { it.games >= MIN_GAMES }
            return PlayerRanking(
                ranked = enough.sortedWith(order).map { record ->
                    RankedRecord(1 + enough.count { order.compare(it, record) < 0 }, record)
                },
                unranked = few,
            )
        }

        private fun isCounted(game: SavedGame, since: Long?): Boolean {
            val finishedAt = game.finishedAt ?: return false
            return since == null || finishedAt >= since
        }
    }
}
