package com.leclaude.tableurplus.domain.papayoo.stats

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooBetOutcome
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRanking
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRevengeRules
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.stats.DatedScore
import com.leclaude.tableurplus.domain.stats.GameResult
import com.leclaude.tableurplus.domain.stats.GameStats
import com.leclaude.tableurplus.domain.stats.RoundBins

/**
 * Statistiques d'un joueur au Papayoo (docs/REGLES.md, § 7).
 *
 * Les scores sont les résultats de manche (après Grand Chelem, bonus et paris), sur les seules manches qu'il a jouées ;
 * un score d'arrivée n'est pas une manche.
 * Les manches copiées d'une autre partie sont ignorées : elles y comptent déjà.
 *
 * @property roundsWithoutPoints manches où il n'a ramassé aucun point dans ses plis.
 * @property papayooTaken manches où il a ramassé le Papayoo, parmi [papayooKnownRounds],
 *   manches où le détenteur du Papayoo a été saisi.
 * @property papayooGiven manches où un autre a ramassé le Papayoo qu'il a joué, parmi [papayooGiverKnownRounds],
 *   manches jouées avec la variante « Vengeance ».
 * @property revengesTaken Papayoos rendus à qui les lui avait donnés, parmi [revengesOpened], Papayoos reçus qu'il
 *   pouvait rendre.
 */
data class PapayooPlayerStats(
    val common: GameStats,
    val roundsWithoutPoints: Int,
    val papayooTaken: Int,
    val papayooKnownRounds: Int,
    val betsPlaced: Int,
    val betsWon: Int,
    val grandSlams: Int,
    val papayooGiven: Int,
    val papayooGiverKnownRounds: Int,
    val revengesTaken: Int,
    val revengesOpened: Int,
) {
    companion object {
        /** Tranches : ≤ 0, 1–20, 21–40, 41–60, 61–80, 81–120, 121 et plus. */
        val BINS = RoundBins(listOf(0, 20, 40, 60, 80, 120))

        fun of(player: PlayerId, games: List<PapayooSavedGame>): PapayooPlayerStats {
            val mine = games.filter { player in it.progress.allPlayers }
            val rounds = mine.flatMap { game ->
                game.progress.rounds
                    .filter { player in it.rules.players && !it.record.inherited }
                    .map { game.lastActivityAt to it }
            }
            val scores = rounds.map { (_, round) -> round.score.players.getValue(player) }
            val papayooHolders = rounds.mapNotNull { (_, round) -> round.record.input.papayooHolder }
            val withRevenge = rounds.map { (_, round) -> round }.filter { it.rules.variants.revenge != null }
            val revengesTaken = withRevenge.mapNotNull { it.score.revenge?.revenge }
                .filter { it.avenger == player }.sumOf { it.papayoos }
            val opened = withRevenge.mapNotNull { PapayooRevengeRules.opened(it.rules.revenges, it.record.input) }
            return PapayooPlayerStats(
                common = GameStats.of(
                    gamesPlayed = mine.size,
                    rounds = rounds.map { (date, round) -> DatedScore(round.score.totalOf(player), date) },
                    bins = BINS,
                    results = mine.mapNotNull { result(player, it) },
                    order = PapayooRanking.ORDER,
                ),
                roundsWithoutPoints = scores.count { it.trickPoints == 0 },
                papayooTaken = papayooHolders.count { it == player },
                papayooKnownRounds = papayooHolders.size,
                betsPlaced = scores.count { it.bet != null },
                betsWon = scores.count { it.bet is PapayooBetOutcome.Won },
                grandSlams = rounds.count { (_, round) -> round.score.grandSlam == player },
                papayooGiven = withRevenge.count {
                    it.record.input.papayooGiver == player && it.record.input.papayooHolder != player
                },
                papayooGiverKnownRounds = withRevenge.size,
                revengesTaken = revengesTaken,
                // Un même Papayoo peut être rendu dans une partie et dans sa copie.
                revengesOpened = maxOf(opened.count { it.avenger == player }, revengesTaken),
            )
        }

        /** Null si la partie est en cours, ou pour un joueur parti avant la fin : il est hors classement. */
        private fun result(player: PlayerId, game: PapayooSavedGame): GameResult? {
            val finish = game.finish ?: return null
            return game.progress.ranking.firstOrNull { it.player == player }?.let {
                GameResult(it.place, it.total, finish.at)
            }
        }
    }
}
