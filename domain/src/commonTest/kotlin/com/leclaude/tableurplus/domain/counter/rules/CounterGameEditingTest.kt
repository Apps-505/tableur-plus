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

/** Changer la fin d'une partie commencée, reprise ou copiée (docs/REGLES.md, « Compteur libre »). */
class CounterGameEditingTest {

    private val target = CounterEnd.Target(1000)

    private fun game(
        end: CounterEnd,
        vararg rounds: CounterRoundRecord,
        changes: List<CounterEndChange> = emptyList(),
    ) = CounterSavedGame(
        id = 1,
        createdAt = 1,
        counter = Counter(1, "Belote", "four_leaf_clover", ScoreOrder.HIGHEST_WINS, CounterEnd.Manual),
        players = listOf(CAMILLE, PAUL, JULIE),
        end = end,
        records = rounds.toList(),
        finish = null,
        changes = changes,
    )

    /** Exemple 1, terminé à 1010, 1040 et 500. */
    private val finished = game(target, round(950, 980, 400), round(60, 60, 100))

    @Test
    fun example7TheNewTargetIsAboveEveryTotal() {
        assertRefused("Fin déjà atteinte") { CounterGameEditing.change(finished, target) }
        assertRefused("Fin déjà atteinte") { CounterGameEditing.change(finished, CounterEnd.Target(1040)) }
        listOf(CounterEnd.Target(1041), CounterEnd.Manual).forEach { end ->
            assertEquals(CounterEndChange(beforeRound = 3, end), CounterGameEditing.change(finished, end))
        }
    }

    @Test
    fun example7MoreRoundsAreNeeded() {
        val game = game(CounterEnd.RoundCount(1), round(1, 2, 3))
        assertRefused("Fin déjà atteinte") { CounterGameEditing.change(game, CounterEnd.RoundCount(1)) }
        listOf(CounterEnd.RoundCount(2), CounterEnd.Manual).forEach { end ->
            assertEquals(CounterEndChange(beforeRound = 2, end), CounterGameEditing.change(game, end))
        }
    }

    @Test
    fun theChangedEndIsInForce() {
        val changed = finished.copy(changes = listOf(CounterEndChange(3, CounterEnd.Target(1041))))
        assertFalse(changed.progress.isOver)
        assertEquals(CounterEnd.Target(1041), changed.progress.setup.end)
        assertTrue(changed.copy(records = changed.records + round(0, 1, 0)).progress.isOver)
    }

    @Test
    fun theLastChangeWins() {
        val changes = listOf(CounterEndChange(2, CounterEnd.Manual), CounterEndChange(1, CounterEnd.RoundCount(1)))
        assertFalse(game(target, round(1, 2, 3), changes = changes).progress.isOver)
    }

    @Test
    fun aSecondChangeBeforeTheSameRoundIsComparedToTheEndBeforeBoth() {
        val changed = game(target, round(1, 2, 3), changes = listOf(CounterEndChange(2, CounterEnd.Manual)))
        assertNull(CounterGameEditing.change(changed, target))
        assertEquals(CounterEndChange(2, CounterEnd.Manual), CounterGameEditing.change(changed, CounterEnd.Manual))
    }

    @Test
    fun aChangeAlreadyPlayedStays() {
        val changed = game(target, round(1, 2, 3), changes = listOf(CounterEndChange(1, CounterEnd.Manual)))
        assertNull(CounterGameEditing.change(changed, CounterEnd.Manual))
        assertEquals(CounterEndChange(2, target), CounterGameEditing.change(changed, target))
    }

    @Test
    fun misplacedChangesAreRefused() {
        val first = CounterEndChange(1, CounterEnd.Manual)
        assertRefused("même manche") { game(target, changes = listOf(first, first.copy(end = target))).progress }
        assertRefused("après la prochaine") { game(target, changes = listOf(first.copy(beforeRound = 2))).progress }
        assertRefused("à partir de 1") { CounterEndChange(0, CounterEnd.Manual) }
    }
}
