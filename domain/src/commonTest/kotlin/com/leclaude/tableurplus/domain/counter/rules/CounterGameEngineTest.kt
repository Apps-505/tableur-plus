package com.leclaude.tableurplus.domain.counter.rules

import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterLimits
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.testing.assertRefused
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal val CAMILLE = PlayerId(1)
internal val PAUL = PlayerId(2)
internal val JULIE = PlayerId(3)

/** Manche : points de Camille, Paul et Julie. */
internal fun round(camille: Int, paul: Int, julie: Int) =
    CounterRoundRecord(mapOf(CAMILLE to camille, PAUL to paul, JULIE to julie))

internal fun play(order: ScoreOrder, end: CounterEnd, vararg rounds: CounterRoundRecord) =
    CounterGameEngine.progress(CounterGameSetup(listOf(CAMILLE, PAUL, JULIE), order, end), rounds.toList())

private fun CounterGameProgress.places() = ranking.associate { it.player to it.place }

/** Exemples de docs/REGLES.md, « Compteur libre ». */
class CounterGameEngineTest {

    private val highest = ScoreOrder.HIGHEST_WINS
    private val lowest = ScoreOrder.LOWEST_WINS

    @Test
    fun example1TheBestTotalWinsWhenTwoPlayersPassTheTarget() {
        val game = play(highest, CounterEnd.Target(1000), round(950, 980, 400), round(60, 60, 100))
        assertEquals(mapOf(CAMILLE to 1010, PAUL to 1040, JULIE to 500), game.totals)
        assertTrue(game.isOver)
        assertEquals(mapOf(PAUL to 1, CAMILLE to 2, JULIE to 3), game.places())
        assertEquals(setOf(PAUL), game.winners)
    }

    @Test
    fun example2ATieForFirstPlaceIsShared() {
        val game = play(highest, CounterEnd.Target(1000), round(960, 980, 600), round(60, 40, 100))
        assertEquals(mapOf(CAMILLE to 1020, PAUL to 1020, JULIE to 700), game.totals)
        assertTrue(game.isOver)
        assertEquals(mapOf(CAMILLE to 1, PAUL to 1, JULIE to 3), game.places())
        assertEquals(setOf(CAMILLE, PAUL), game.winners)
    }

    @Test
    fun example3TheTargetIsReachedExactly() {
        val end = CounterEnd.Target(1000)
        assertFalse(play(highest, end, round(990, 0, 0), round(9, 0, 0)).isOver)
        assertTrue(play(highest, end, round(990, 0, 0), round(10, 0, 0)).isOver)
        assertTrue(play(highest, end, round(990, 0, 0), round(11, 0, 0)).isOver)
    }

    @Test
    fun example4TheLowestTotalWinsWhenSomeonePassesTheLimit() {
        val game = play(lowest, CounterEnd.Target(100), round(45, 80, 60), round(10, 25, 30))
        assertEquals(mapOf(CAMILLE to 55, PAUL to 105, JULIE to 90), game.totals)
        assertTrue(game.isOver)
        assertEquals(mapOf(CAMILLE to 1, JULIE to 2, PAUL to 3), game.places())
    }

    @Test
    fun example5NegativeScoresAddUp() {
        val rounds = arrayOf(round(-26, 78, -52), round(78, -26, -52), round(-52, -26, 78))
        val end = CounterEnd.RoundCount(3)
        assertFalse(play(highest, end, *rounds.copyOf(2).requireNoNulls()).isOver)
        val game = play(highest, end, *rounds)
        assertEquals(mapOf(CAMILLE to 0, PAUL to 26, JULIE to -26), game.totals)
        assertTrue(game.isOver)
        assertEquals(mapOf(PAUL to 1, CAMILLE to 2, JULIE to 3), game.places())
    }

    @Test
    fun aNewGameIsNotOverAndEveryoneIsTied() {
        val game = play(highest, CounterEnd.Target(1))
        assertFalse(game.isOver)
        assertEquals(mapOf(CAMILLE to 1, PAUL to 1, JULIE to 1), game.places())
    }

    @Test
    fun aManualGameNeverEndsByItself() {
        assertFalse(play(highest, CounterEnd.Manual, round(9999, 9999, 9999)).isOver)
    }

    @Test
    fun eachRoundKeepsItsTotals() {
        val game = play(lowest, CounterEnd.Manual, round(1, 2, 3), round(10, 0, -5))
        assertEquals(listOf(1, 2), game.rounds.map { it.number })
        assertEquals(mapOf(CAMILLE to 1, PAUL to 2, JULIE to 3), game.rounds[0].totalsAfter)
        assertEquals(mapOf(CAMILLE to 11, PAUL to 2, JULIE to -2), game.rounds[1].totalsAfter)
    }

    @Test
    fun everyPlayerNeedsAScoreEvenZero() {
        val setup = CounterGameSetup(listOf(CAMILLE, PAUL), highest, CounterEnd.Manual)
        CounterGameEngine.validate(setup, mapOf(CAMILLE to 0, PAUL to 0))
        assertRefused("Score manquant") { CounterGameEngine.validate(setup, mapOf(CAMILLE to 0)) }
        assertRefused("en trop") { CounterGameEngine.validate(setup, mapOf(CAMILLE to 0, PAUL to 0, JULIE to 0)) }
        assertRefused("Score manquant") { CounterGameEngine.progress(setup, listOf(CounterRoundRecord(emptyMap()))) }
    }

    @Test
    fun aRoundScoreHasFourDigitsAtMost() {
        val setup = CounterGameSetup(listOf(CAMILLE, PAUL), highest, CounterEnd.Manual)
        CounterGameEngine.validate(setup, mapOf(CAMILLE to 9999, PAUL to -9999))
        assertRefused("hors limites") { CounterGameEngine.validate(setup, mapOf(CAMILLE to 10_000, PAUL to 0)) }
        assertRefused("hors limites") { CounterGameEngine.validate(setup, mapOf(CAMILLE to 0, PAUL to -10_000)) }
    }

    @Test
    fun aGameHasTwoToEightDifferentPlayers() {
        fun setup(count: Int) = CounterGameSetup((1L..count).map(::PlayerId), highest, CounterEnd.Manual)
        assertEquals(CounterLimits.PLAYERS, setup(2).players.size..setup(8).players.size)
        assertRefused("Nombre de joueurs") { setup(1) }
        assertRefused("Nombre de joueurs") { setup(9) }
        assertRefused("deux fois") { CounterGameSetup(listOf(CAMILLE, CAMILLE), highest, CounterEnd.Manual) }
    }

    @Test
    fun theEndHasLimits() {
        listOf(1, 99_999).forEach { CounterEnd.Target(it) }
        listOf(0, 100_000).forEach { assertRefused("Score de fin") { CounterEnd.Target(it) } }
        listOf(1, 99).forEach { CounterEnd.RoundCount(it) }
        listOf(0, 100).forEach { assertRefused("Nombre de manches") { CounterEnd.RoundCount(it) } }
    }
}
