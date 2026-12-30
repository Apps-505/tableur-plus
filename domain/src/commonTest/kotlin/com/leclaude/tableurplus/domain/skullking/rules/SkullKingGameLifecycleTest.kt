package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_GAME
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_SETUP
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_TIE_BREAK
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkullKingGameLifecycleTest {

    private fun game(rounds: Int, finish: SkullKingFinishState? = null) = SkullKingSavedGame(
        id = 1,
        createdAt = 1,
        setup = SKULL_KING_SETUP,
        records = SKULL_KING_GAME.take(rounds),
        finish = finish,
    )

    @Test
    fun theGameEndsAfterTheTenthRoundAndKeepsItsFirstDate() {
        assertNull(SkullKingGameLifecycle.finishAfterChange(game(9).progress, null, now = 5))
        val end = SkullKingGameLifecycle.finishAfterChange(game(10).progress, null, now = 5)
        assertEquals(SkullKingFinishState(at = 5, manual = false), end)
        assertEquals(end, SkullKingGameLifecycle.finishAfterChange(game(10).progress, end, now = 9))
        assertNull(SkullKingGameLifecycle.finishAfterChange(game(9).progress, end, now = 9))
    }

    @Test
    fun aGameStoppedByHandStaysFinished() {
        val stopped = SkullKingFinishState(5, manual = true)
        assertEquals(stopped, SkullKingGameLifecycle.finishAfterChange(game(3).progress, stopped, now = 9))
        assertTrue(game(3, stopped).isFinished)
        assertFalse(game(3).isFinished)
    }

    @Test
    fun aGameStoppedByHandContinuesAsPlannedAndAFullGameGetsOneMoreRound() {
        assertEquals(10, SkullKingGameLifecycle.roundCountToContinue(game(3).progress))
        assertEquals(10, SkullKingGameLifecycle.roundCountToContinue(game(9).progress))
        assertEquals(11, SkullKingGameLifecycle.roundCountToContinue(game(10).progress))
        val broken = game(10).copy(records = SKULL_KING_GAME + SKULL_KING_TIE_BREAK, roundCount = 11)
        assertEquals(12, SkullKingGameLifecycle.roundCountToContinue(broken.progress))
    }

    @Test
    fun aDeletedTieBreakCanBePlayedAgainButNotTheOnesAfter() {
        assertEquals(11, SkullKingGameLifecycle.roundCountAfterDeletion(roundCount = 11, left = 10))
        assertEquals(10, SkullKingGameLifecycle.roundCountAfterDeletion(roundCount = 11, left = 9))
        assertEquals(10, SkullKingGameLifecycle.roundCountAfterDeletion(roundCount = 10, left = 9))
        assertEquals(10, SkullKingGameLifecycle.roundCountAfterDeletion(roundCount = 10, left = 2))
        assertEquals(12, SkullKingGameLifecycle.roundCountAfterDeletion(roundCount = 12, left = 11))
    }
}
