package com.leclaude.tableurplus.feature.counter.game

import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.rules.CounterEndChange
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.CounterGames.round
import com.leclaude.tableurplus.testing.SampleGames
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.junit.Test
import kotlin.Float
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CounterGameUiMapperTest {

    private fun map(game: CounterSavedGame) = CounterGameUiMapper.map(game, SampleGames.players)

    @Test
    fun `example 1, the highest total comes first`() {
        val game = CounterGames.game(round(950, 980, 400), round(60, 60, 100))
        val ui = map(game.copy(finish = CounterFinishState(at = 1, manual = false)))
        assertEquals(listOf("Paul" to 1040, "Camille" to 1010, "Julie" to 500), ui.ranking.map { it.name to it.total })
        assertEquals(listOf(1, 0, 2), ui.ranking.map { it.colorIndex })
        assertEquals(listOf(1f, 1f, 0.5f), ui.ranking.map { it.progress })
        assertEquals(listOf<Int?>(60, 60, 100), ui.ranking.map { it.lastRound })
        assertEquals(listOf("Paul"), ui.winners)
        assertEquals(listOf<Int?>(0, 950, 1010), ui.series.first().points)
        assertEquals(listOf<Int?>(950, 60), ui.series.first().rounds)
        assertEquals(listOf(listOf(950, 980, 400), listOf(60, 60, 100)), ui.rounds)
    }

    @Test
    fun `nobody has won before the end, and a negative total leaves its bar empty`() {
        val ui = map(CounterGames.game(round(-50, 20, 30)))
        assertEquals(emptyList(), ui.winners)
        assertEquals(0f, ui.ranking.last().progress)
        assertNull(map(CounterGames.game()).ranking.first().lastRound)
    }

    @Test
    fun `there is no bar without a score to reach`() {
        val counter = CounterGames.belote.copy(end = CounterEnd.Manual)
        assertEquals(
            setOf<Float?>(null),
            map(CounterGames.game(round(1, 2, 3), counter = counter)).ranking.map { it.progress }.toSet(),
        )
    }

    @Test
    fun `each change of end is compared to the one before, whatever their order`() {
        val changes = listOf(CounterEndChange(3, CounterEnd.Manual), CounterEndChange(2, CounterEnd.RoundCount(5)))
        val ui = map(CounterGames.game(round(1, 2, 3), round(1, 2, 3)).copy(changes = changes))
        val expected = listOf(
            CounterChangeRow(2, CounterEnd.Target(1000), CounterEnd.RoundCount(5)),
            CounterChangeRow(3, CounterEnd.RoundCount(5), CounterEnd.Manual),
        )
        assertEquals(expected, ui.changes)
        assertEquals(CounterEnd.Manual, ui.end)
    }
}
