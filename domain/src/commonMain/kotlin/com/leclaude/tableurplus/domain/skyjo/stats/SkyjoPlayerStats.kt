package com.leclaude.tableurplus.domain.skyjo.stats

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoAdjustment
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoClosing
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoPlayerRound
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoProgressRound
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRanking
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundScorer
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.domain.stats.DatedScore
import com.leclaude.tableurplus.domain.stats.GameResult
import com.leclaude.tableurplus.domain.stats.GameStats
import com.leclaude.tableurplus.domain.stats.RoundBins

/**
 * Statistiques d'un joueur au Skyjo (docs/REGLES.md, § 7).
 *
 * Les scores sont les scores retenus, avant Sauvetage et Palier, sur les seules manches qu'il a jouées ;
 * un score d'arrivée n'est pas une manche.
 * Les manches copiées d'une autre partie sont ignorées : elles y comptent déjà.
 *
 * @property closings manches qu'il a fermées, dont [successfulClosings] avec strictement le plus petit score.
 * @property eliminations sorties en Survie, même suivies d'un retour en jeu.
 * @property kitsReceived kits de secours reçus pour une manche qui restait à jouer.
 */
data class SkyjoPlayerStats(
    val common: GameStats,
    val closings: Int,
    val successfulClosings: Int,
    val rescues: Int,
    val milestones: Int,
    val eliminations: Int,
    val kitsReceived: Int,
) {
    /** Une manche jouée par le joueur : son résultat, la date de sa partie et le kit reçu ou non. */
    private data class Played(val result: SkyjoPlayerRound, val playedAt: Long, val kit: Boolean)

    companion object {
        /** Tranches : ≤ 0, 1–10, 11–20, 21–30, 31–40, 41–60, 61 et plus. */
        val BINS = RoundBins(listOf(0, 10, 20, 30, 40, 60))

        fun of(player: PlayerId, games: List<SkyjoSavedGame>): SkyjoPlayerStats {
            val mine = games.filter { player in it.progress.allPlayers }
            val rounds = mine.flatMap { played(player, it) }
            return SkyjoPlayerStats(
                common = GameStats.of(
                    gamesPlayed = mine.size,
                    rounds = rounds.map { DatedScore(it.result.score, it.playedAt) },
                    bins = BINS,
                    results = mine.mapNotNull { result(player, it) },
                    order = SkyjoRanking.ORDER,
                ),
                closings = rounds.count { it.result.closing != SkyjoClosing.NONE },
                successfulClosings = rounds.count { it.result.closing == SkyjoClosing.SUCCESS },
                rescues = rounds.count { it.result.adjustment == SkyjoAdjustment.RESCUE },
                milestones = rounds.count { it.result.adjustment == SkyjoAdjustment.MILESTONE },
                eliminations = rounds.count { it.result.eliminated },
                kitsReceived = rounds.count { it.kit },
            )
        }

        private fun played(player: PlayerId, game: SkyjoSavedGame): List<Played> = game.progress.rounds
            .filterNot { it.record.inherited }
            .mapNotNull { round ->
                round.results[player]?.let { Played(it, game.lastActivityAt, kit = getsKit(player, round, game)) }
            }

        /** Pas de kit à la dernière manche d'une partie terminée : il ne reste rien à jouer. */
        private fun getsKit(player: PlayerId, round: SkyjoProgressRound, game: SkyjoSavedGame): Boolean {
            val over = game.isFinished || game.progress.isOver
            return !(over && round.number == game.progress.rounds.size) &&
                player in SkyjoRoundScorer(round.rules.settings).kitHolders(round.results)
        }

        /** Null si la partie est en cours, ou pour un joueur parti avant la fin : il est hors classement. */
        private fun result(player: PlayerId, game: SkyjoSavedGame): GameResult? {
            val finish = game.finish ?: return null
            return game.progress.ranking.firstOrNull { it.player == player }?.let {
                GameResult(it.place, it.total, finish.at)
            }
        }
    }
}
