package com.leclaude.tableurplus.domain.counter.stats

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.rules.CounterRoundRecord
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.stats.GameResult
import com.leclaude.tableurplus.domain.testing.assertRefused
import kotlin.test.Test
import kotlin.test.assertEquals

class CounterPlayerStatsTest {
    private val camille = PlayerId(1)
    private val paul = PlayerId(2)
    private val absent = PlayerId(3)
    private val order = ScoreOrder.HIGHEST_WINS
    private val belote = Counter(1, "Belote", "four_leaf_clover", order, CounterEnd.Manual)

    private fun round(camille: Int, paul: Int, inherited: Boolean = false) =
        CounterRoundRecord(mapOf(this.camille to camille, this.paul to paul), inherited)

    private fun game(id: Long, vararg rounds: CounterRoundRecord, finishedAt: Long? = null) = CounterSavedGame(
        id = id,
        createdAt = id,
        counter = belote,
        players = listOf(camille, paul),
        end = CounterEnd.Manual,
        records = rounds.toList(),
        finish = finishedAt?.let { CounterFinishState(it, manual = true) },
    )

    @Test
    fun theHighestRoundIsTheBest() {
        val games = listOf(game(1, round(10, 90), round(-20, 5), finishedAt = 7), game(2, round(50, 0)))
        val stats = CounterPlayerStats.of(camille, games, order)
        assertEquals(2, stats.gamesPlayed)
        assertEquals(3, stats.roundsPlayed)
        assertEquals(50, stats.bestRound?.score)
        assertEquals(-20, stats.worstRound?.score)
        assertEquals(listOf(GameResult(place = 2, finalScore = -10, finishedAt = 7)), stats.results)
        assertEquals(1, CounterPlayerStats.of(paul, games, order).wins)
    }

    @Test
    fun copiedRoundsCountOnlyOnce() {
        val copy = game(2, round(10, 90, inherited = true), round(4, 6), finishedAt = 8)
        val stats = CounterPlayerStats.of(camille, listOf(copy), order)
        assertEquals(1, stats.roundsPlayed)
        assertEquals(4, stats.bestRound?.score)
        assertEquals(14, stats.results.single().finalScore)
    }

    @Test
    fun someoneWhoDidNotPlayHasNothing() {
        assertEquals(0, CounterPlayerStats.of(absent, listOf(game(1, round(1, 2), finishedAt = 3)), order).gamesPlayed)
    }

    @Test
    fun twoCountersAreNeverMixed() {
        val tarot = game(2).copy(counter = belote.copy(id = 2, name = "Tarot"))
        assertRefused("plusieurs compteurs") { CounterPlayerStats.of(camille, listOf(game(1), tarot), order) }
    }
}
