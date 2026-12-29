package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.testing.assertRefused
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal val A = PlayerId(1)
internal val B = PlayerId(2)
internal val C = PlayerId(3)
internal val D = PlayerId(4)

/** Manche fermée par le premier joueur cité. */
internal fun round(vararg scores: Pair<PlayerId, Int>) =
    SkyjoRoundRecord(SkyjoRoundInput(mapOf(*scores), scores.first().first))

internal val CLASSIC = SkyjoGameMode.CLASSIC.settings
internal val SURVIVAL_ONLY = SkyjoGameSettings(variants = SkyjoVariants(survival = true, rescueKit = true))

class SkyjoGameEngineTest {

    private fun play(settings: SkyjoGameSettings, vararg rounds: SkyjoRoundRecord) =
        SkyjoGameEngine.progress(SkyjoGameSetup(listOf(A, B, C), settings), rounds.toList())

    private fun places(progress: SkyjoGameProgress) = progress.ranking.map { it.player to it.place }

    @Test
    fun newGameStartsAtZero() {
        val game = play(CLASSIC)
        assertEquals(mapOf(A to 0, B to 0, C to 0), game.totals)
        assertFalse(game.isOver)
        assertEquals(emptySet(), game.kitHolders)
        assertEquals(1, game.nextRound.number)
    }

    @Test
    fun classicGameEndsWhenTheLimitIsReached() {
        val first = round(A to 1, B to 60, C to 10)
        assertFalse(play(CLASSIC, first).isOver)
        val game = play(CLASSIC, first, round(A to 1, B to 40, C to 10))
        assertTrue(game.isOver)
        assertEquals(100, game.totals[B])
        assertEquals(setOf(A), game.winners)
    }

    @Test
    fun rescuedPlayerDoesNotEndTheGame() {
        val game = play(SkyjoGameSettings(variants = SkyjoVariants(rescue = true)), round(A to 1, B to 100, C to 10))
        assertFalse(game.isOver)
        assertEquals(50, game.totals[B])
    }

    @Test
    fun maxRoundsEndTheGame() {
        val rounds = arrayOf(round(A to 1, B to 2, C to 3), round(A to 1, B to 2, C to 3))
        assertTrue(play(SkyjoGameSettings(SkyjoGameEnd.RoundCount(2)), *rounds).isOver)
        assertTrue(play(SkyjoGameSettings(SkyjoGameEnd.PointLimit(maxRounds = 2)), *rounds).isOver)
        assertFalse(play(SkyjoGameSettings(SkyjoGameEnd.RoundCount(3)), *rounds).isOver)
    }

    @Test
    fun roundCountHasNoPointLimit() {
        assertFalse(play(SkyjoGameSettings(SkyjoGameEnd.RoundCount(3)), round(A to 1, B to 130, C to 3)).isOver)
    }

    @Test
    fun survivalGoesOnUntilOnePlayerRemains() {
        val first = round(A to 1, B to 101, C to 90)
        val game = play(SURVIVAL_ONLY, first)
        assertFalse(game.isOver)
        assertEquals(mapOf(B to 1), game.eliminations)
        assertEquals(listOf(A, C), game.nextRound.players)
        assertEquals(setOf(C), game.kitHolders)

        val end = play(SURVIVAL_ONLY, first, round(A to 1, C to 30))
        assertTrue(end.isOver)
        assertEquals(emptySet(), end.kitHolders)
        assertEquals(mapOf(A to 2, B to 101, C to 120), end.rounds.last().totalsAfter)
        // Le dernier sorti est devant, même avec un total plus élevé.
        assertEquals(listOf(A to 1, C to 2, B to 3), places(end))
    }

    @Test
    fun lastPlayersEliminatedTogetherAreRankedByTotal() {
        val game = play(SURVIVAL_ONLY, round(A to 130, B to 120, C to 110))
        assertTrue(game.isOver)
        assertEquals(listOf(C to 1, B to 2, A to 3), places(game))
    }

    @Test
    fun tiedPlayersShareTheirPlace() {
        val game = play(CLASSIC, round(C to 9, A to 4, B to 4))
        assertEquals(setOf(A, B), game.winners)
        assertEquals(listOf(A to 1, B to 1, C to 3), places(game))
    }

    @Test
    fun invalidInputsAreDetected() {
        val players = listOf(A, B)

        fun errors(closer: PlayerId, vararg scores: Pair<PlayerId, Int>) =
            SkyjoRoundScorer.validate(SkyjoRoundInput(mapOf(*scores), closer), players)
        assertEquals(emptySet(), errors(A, A to -17, B to 142))
        assertEquals(setOf(SkyjoRoundError.MISSING_SCORE), errors(A, A to 1))
        assertEquals(setOf(SkyjoRoundError.UNEXPECTED_SCORE), errors(A, A to 1, B to 2, C to 3))
        assertEquals(setOf(SkyjoRoundError.IMPOSSIBLE_SCORE), errors(A, A to 1, B to 143))
        assertEquals(setOf(SkyjoRoundError.INVALID_CLOSER), errors(C, A to 1, B to 2))
    }

    @Test
    fun setupIsChecked() {
        assertRefused("Nombre de joueurs invalide") { SkyjoGameSetup(listOf(A), CLASSIC) }
        assertRefused("figure deux fois") { SkyjoGameSetup(listOf(A, A), CLASSIC) }
        assertRefused("Nombre de joueurs invalide") { SkyjoGameSetup((1L..9L).map(::PlayerId), CLASSIC) }
    }

    @Test
    fun currentGameIsTheLastUsedUnfinishedOne() {
        fun game(id: Long, activity: Long, finish: SkyjoFinishState? = null) = SkyjoSavedGame(
            id,
            createdAt = id,
            SkyjoGameSetup(listOf(A, B), CLASSIC),
            emptyList(),
            finish,
            lastActivityAt = activity,
        )
        val finished = game(3, activity = 90, finish = SkyjoFinishState(90, manual = true))
        assertEquals(1L, SkyjoGameLifecycle.current(listOf(game(1, 50), game(2, 40), finished))?.id)
        assertEquals(2L, SkyjoGameLifecycle.current(listOf(game(1, 50), game(2, 50)))?.id)
        assertNull(SkyjoGameLifecycle.current(listOf(finished)))
    }

    @Test
    fun finishFollowsTheRoundsUnlessManual() {
        val over = play(CLASSIC, round(A to 1, B to 100, C to 3))
        val running = play(CLASSIC)
        val manual = SkyjoFinishState(5, manual = true)
        assertEquals(SkyjoFinishState(9, manual = false), SkyjoGameLifecycle.finishAfterChange(over, null, now = 9))
        assertEquals(
            SkyjoFinishState(5, false),
            SkyjoGameLifecycle.finishAfterChange(over, SkyjoFinishState(5, false), now = 9),
        )
        assertNull(SkyjoGameLifecycle.finishAfterChange(running, SkyjoFinishState(5, false), now = 9))
        assertEquals(manual, SkyjoGameLifecycle.finishAfterChange(running, manual, now = 9))
    }
}
