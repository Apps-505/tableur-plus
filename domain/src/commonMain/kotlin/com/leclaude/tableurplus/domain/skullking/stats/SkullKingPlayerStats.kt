package com.leclaude.tableurplus.domain.skullking.stats

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRanking
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundResult
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.domain.stats.DatedScore
import com.leclaude.tableurplus.domain.stats.GameResult
import com.leclaude.tableurplus.domain.stats.GameStats
import com.leclaude.tableurplus.domain.stats.RoundBins
import com.leclaude.tableurplus.domain.stats.averageOrNull

/**
 * Statistiques d'un joueur au Skull King (docs/REGLES.md, § 7).
 *
 * Les manches copiées d'une autre partie sont ignorées : elles y comptent déjà.
 *
 * @property bidsMade mises réussies, mises à zéro comprises, sur toutes ses manches (`common.roundsPlayed`).
 * @property zeroBids mises à zéro, dont [zeroBidsMade] réussies.
 * @property averageBonus bonus moyen par manche, celles sans bonus comprises ; null sans manche.
 */
data class SkullKingPlayerStats(
    val common: GameStats,
    val bidsMade: Int,
    val zeroBids: Int,
    val zeroBidsMade: Int,
    val averageBonus: Double?,
) {
    /** Une manche du joueur : sa saisie, son résultat et la date de sa partie. */
    private data class Played(val line: SkullKingPlayerRound, val result: SkullKingRoundResult, val playedAt: Long)

    companion object {
        /** Tranches : −50 et moins, −40 à −10, 0 à 30, 40 à 60, 70 à 100, 110 et plus. */
        val BINS = RoundBins(listOf(-50, -10, 30, 60, 100), step = SkullKingGameLimits.BONUS_STEP)

        fun of(player: PlayerId, games: List<SkullKingSavedGame>): SkullKingPlayerStats {
            val mine = games.filter { player in it.setup.players }
            val rounds = mine.flatMap { played(player, it) }
            val zeroBids = rounds.filter { it.line.bid == 0 }
            return SkullKingPlayerStats(
                common = GameStats.of(
                    gamesPlayed = mine.size,
                    rounds = rounds.map { DatedScore(it.result.score, it.playedAt) },
                    bins = BINS,
                    results = mine.mapNotNull { result(player, it) },
                    order = SkullKingRanking.ORDER,
                ),
                bidsMade = rounds.count { it.line.isMade },
                zeroBids = zeroBids.size,
                zeroBidsMade = zeroBids.count { it.line.isMade },
                averageBonus = rounds.map { it.result.bonus }.averageOrNull(),
            )
        }

        private fun played(player: PlayerId, game: SkullKingSavedGame): List<Played> = game.progress.rounds
            .filterNot { it.record.inherited }
            .map { round ->
                Played(
                    line = round.record.input.players.getValue(player),
                    result = round.results.getValue(player),
                    playedAt = game.lastActivityAt,
                )
            }

        /** Null si la partie est en cours. */
        private fun result(player: PlayerId, game: SkullKingSavedGame): GameResult? = game.finish?.let { finish ->
            val ranked = game.progress.ranking.first { it.player == player }
            GameResult(ranked.place, ranked.total, finish.at)
        }
    }
}
