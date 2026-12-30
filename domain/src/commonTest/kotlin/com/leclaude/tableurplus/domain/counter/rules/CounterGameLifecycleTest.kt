package com.leclaude.tableurplus.domain.counter.rules

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CounterGameLifecycleTest {

    private val target = CounterEnd.Target(1000)
    private val finished = play(ScoreOrder.HIGHEST_WINS, target, round(950, 980, 400), round(60, 60, 100))

    @Test
    fun theGameEndsWithItsRuleAndKeepsItsFirstDate() {
        val end = CounterGameLifecycle.finishAfterChange(finished, current = null, now = 5)
        assertEquals(CounterFinishState(at = 5, manual = false), end)
        assertEquals(end, CounterGameLifecycle.finishAfterChange(finished, end, now = 9))
    }

    @Test
    fun example6CorrectingTheLastRoundReopensTheGame() {
        val corrected = play(ScoreOrder.HIGHEST_WINS, target, round(950, 980, 400), round(40, 10, 100))
        assertEquals(990, corrected.totals[CAMILLE])
        assertEquals(990, corrected.totals[PAUL])
        assertNull(CounterGameLifecycle.finishAfterChange(corrected, CounterFinishState(5, manual = false), now = 9))
    }

    @Test
    fun aGameStoppedByHandStaysFinished() {
        val stopped = CounterFinishState(5, manual = true)
        val running = play(ScoreOrder.HIGHEST_WINS, target, round(1, 2, 3))
        assertEquals(stopped, CounterGameLifecycle.finishAfterChange(running, stopped, now = 9))
    }

    @Test
    fun aGameHasTheOrderOfItsCounterAndItsOwnEnd() {
        val counter = Counter(1, "Belote", "four_leaf_clover", ScoreOrder.LOWEST_WINS, target)
        val game = CounterSavedGame(
            id = 1,
            createdAt = 1,
            counter = counter,
            players = listOf(CAMILLE, PAUL, JULIE),
            end = CounterEnd.RoundCount(1),
            records = listOf(round(1, 2, 3)),
            finish = null,
        )
        assertFalse(game.isFinished)
        assertTrue(game.copy(finish = CounterFinishState(2, manual = false)).isFinished)
        assertTrue(game.progress.isOver)
        assertEquals(setOf(CAMILLE), game.progress.winners)
    }
}
