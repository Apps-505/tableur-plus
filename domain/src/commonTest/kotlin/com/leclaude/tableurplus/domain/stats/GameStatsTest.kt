package com.leclaude.tableurplus.domain.stats

import com.leclaude.tableurplus.domain.model.ScoreOrder
import kotlin.test.Test
import kotlin.test.assertEquals

class GameStatsTest {

    /** Deux manches à égalité de chaque côté : la plus ancienne compte. */
    private val rounds = listOf(DatedScore(50, 4), DatedScore(-3, 3), DatedScore(50, 2), DatedScore(-3, 1))

    private fun stats(order: ScoreOrder) = GameStats.of(
        gamesPlayed = 1,
        rounds = rounds,
        bins = RoundBins(listOf(0)),
        results = emptyList(),
        order = order,
    )

    @Test
    fun theBestAndWorstRoundsFollowTheOrderOfTheGame() {
        val low = DatedScore(-3, 1)
        val high = DatedScore(50, 2)
        assertEquals(low to high, stats(ScoreOrder.LOWEST_WINS).let { it.bestRound to it.worstRound })
        assertEquals(high to low, stats(ScoreOrder.HIGHEST_WINS).let { it.bestRound to it.worstRound })
    }
}
