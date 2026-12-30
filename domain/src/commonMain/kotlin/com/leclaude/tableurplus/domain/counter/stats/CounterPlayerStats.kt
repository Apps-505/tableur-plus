package com.leclaude.tableurplus.domain.counter.stats

import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.stats.DatedScore
import com.leclaude.tableurplus.domain.stats.GameResult
import com.leclaude.tableurplus.domain.stats.GameStats
import com.leclaude.tableurplus.domain.stats.RoundBins

/**
 * Statistiques d'un joueur à un compteur (docs/REGLES.md, § 7). Les manches copiées d'une autre partie sont ignorées :
 * elles y comptent déjà.
 */
object CounterPlayerStats {
    /** Une seule tranche : la répartition des scores n'est pas affichée. */
    val BINS = RoundBins(emptyList())

    /** [games] : parties d'un même compteur, dont le sens est [order]. */
    fun of(player: PlayerId, games: List<CounterSavedGame>, order: ScoreOrder): GameStats {
        require(games.distinctBy { it.counter.id }.size <= 1) { "Parties de plusieurs compteurs" }
        val mine = games.filter { player in it.players }
        return GameStats.of(
            gamesPlayed = mine.size,
            rounds = mine.flatMap { game ->
                game.records.filterNot { it.inherited }.map {
                    DatedScore(it.scores.getValue(player), game.lastActivityAt)
                }
            },
            bins = BINS,
            results = mine.mapNotNull { result(player, it) },
            order = order,
        )
    }

    /** Null si la partie est en cours. */
    private fun result(player: PlayerId, game: CounterSavedGame): GameResult? = game.finish?.let { finish ->
        val ranked = game.progress.ranking.first { it.player == player }
        GameResult(ranked.place, ranked.total, finish.at)
    }
}
