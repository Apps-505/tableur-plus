package com.leclaude.tableurplus.domain.counter.rules

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.testing.assertRefused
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
    fun example7AStoppedGameContinuesAsItWas() {
        val running = play(ScoreOrder.HIGHEST_WINS, target, round(1, 2, 3))
        assertEquals(target, CounterGameLifecycle.endToContinue(running, newEnd = null))
    }

    @Test
    fun example7TheNewTargetIsAboveEveryTotal() {
        assertRefused("Fin déjà atteinte") { CounterGameLifecycle.endToContinue(finished, newEnd = null) }
        assertRefused("Fin déjà atteinte") { CounterGameLifecycle.endToContinue(finished, CounterEnd.Target(1040)) }
        listOf(CounterEnd.Target(1041), CounterEnd.Manual).forEach {
            assertEquals(it, CounterGameLifecycle.endToContinue(finished, it))
        }
    }

    @Test
    fun example7MoreRoundsAreNeeded() {
        val game = play(ScoreOrder.LOWEST_WINS, CounterEnd.RoundCount(1), round(1, 2, 3))
        assertRefused("Fin déjà atteinte") { CounterGameLifecycle.endToContinue(game, CounterEnd.RoundCount(1)) }
        assertEquals(CounterEnd.RoundCount(2), CounterGameLifecycle.endToContinue(game, CounterEnd.RoundCount(2)))
        assertEquals(CounterEnd.Manual, CounterGameLifecycle.endToContinue(game, CounterEnd.Manual))
    }

    @Test
    fun aGameHasTheOrderOfItsCounterAndItsOwnEnd() {
        val counter = Counter(1, "Belote", "clover", ScoreOrder.LOWEST_WINS, target)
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
