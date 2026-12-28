package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameLifecycle
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRevenge
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Parties de Papayoo enregistrées dans la vraie base, avec les tables communes. */
@RunWith(AndroidJUnit4::class)
class PapayooRepositoryTest : PapayooRepositoryTestBase() {

    @Test
    fun aNewGameKeepsItsSettings() = runTest {
        val setup = PapayooGameSetup(seating, variants, seating[2], PapayooDealerRotation.COUNTERCLOCKWISE)
        val saved = game(games.createGame(setup, target = 300))
        assertEquals(setup, saved.setup)
        assertEquals(300, saved.target)
        assertFalse(saved.isFinished)
        assertEquals("papayoo", database.gameDao().observeAll().first().single().game.type)
    }

    @Test
    fun aGameWithoutAnyRoundHasNothingToCorrect() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        assertFailsWith<IllegalArgumentException> { games.replaceLastRound(id, round(100, 50, 100)) }
        assertFailsWith<IllegalArgumentException> { games.deleteLastRound(id) }
    }

    @Test
    fun roundsAreStoredWithBetsAndTheGameEndsAtTheTarget() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 200)
        games.addRound(id, round(100, 50, 100, bets = mapOf(seating[1] to 50)))
        assertEquals(listOf(100, 0, 100), seating.map { game(id).progress.totals.getValue(it) })
        games.addRound(id, round(100, 50, 100))
        val saved = game(id)
        assertTrue(saved.isFinished)
        assertFalse(saved.finish!!.manual)
        assertEquals(setOf(seating[1]), saved.progress.winners)
        assertFailsWith<IllegalArgumentException> { games.addRound(id, round(100, 50, 100)) }
    }

    @Test
    fun invalidRoundsAreRefused() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, PapayooVariants.NONE), 300)
        assertFailsWith<IllegalArgumentException> { games.addRound(id, round(100, 100, 40)) }
        assertTrue(game(id).records.isEmpty())
    }

    @Test
    fun correctingOrDeletingARoundRecomputesTheEnd() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, PapayooVariants.NONE), 200)
        games.addRound(id, round(50, 50, 150))
        games.addRound(id, round(50, 50, 150))
        assertTrue(game(id).isFinished)

        games.replaceLastRound(id, round(100, 120, 30))
        val corrected = game(id)
        assertFalse(corrected.isFinished)
        assertEquals(180, corrected.progress.totals.getValue(seating[2]))

        games.deleteLastRound(id)
        assertEquals(1, game(id).records.size)
    }

    @Test
    fun aGameCanBeFinishedEarlyAndResumed() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, PapayooVariants.NONE), 300)
        games.addRound(id, round(50, 100, 100))
        games.finishGame(id)
        assertTrue(game(id).finish!!.manual)

        games.resumeGame(id)
        assertNull(game(id).finish)
        assertEquals(300, game(id).target)
    }

    @Test
    fun resumingAFinishedGameNeedsAHigherTarget() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, PapayooVariants.NONE), 150)
        games.addRound(id, round(50, 50, 150))
        assertFailsWith<IllegalArgumentException> { games.resumeGame(id) }
        games.resumeGame(id, newTarget = 400)
        val resumed = game(id)
        assertFalse(resumed.isFinished)
        assertEquals(400, resumed.target)
        assertEquals(150, resumed.records.single().target)
    }

    @Test
    fun duplicateCopiesEveryRoundAsInherited() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 150)
        games.addRound(id, round(50, 50, 150))
        val copyId = games.duplicateGame(id, newTarget = 500)

        val copy = game(copyId)
        assertEquals(id, copy.sourceGameId)
        assertEquals(500, copy.target)
        assertEquals(variants, copy.setup.variants)
        assertEquals(listOf(true), copy.records.map { it.inherited })
        assertEquals(game(id).progress.totals, copy.progress.totals)
        assertTrue(game(id).isFinished)
        assertEquals(listOf(copyId, id), games.observeGames().first().map { it.id })
    }

    @Test
    fun playingOrResumingAGameMakesItTheCurrentOne() = runTest {
        val first = games.createGame(PapayooGameSetup(seating, PapayooVariants.NONE), 300)
        val second = games.createGame(PapayooGameSetup(seating, PapayooVariants.NONE), 300)
        assertEquals(second, PapayooGameLifecycle.current(games.observeGames().first())?.id)

        games.addRound(first, round(50, 50, 150))
        assertEquals(first, PapayooGameLifecycle.current(games.observeGames().first())?.id)

        games.touchGame(second)
        assertEquals(second, PapayooGameLifecycle.current(games.observeGames().first())?.id)
    }

    @Test
    fun aRevengeIsStoredAndFollowsTheCorrectionOfItsRound() = runTest {
        val setup = PapayooGameSetup(seating, PapayooVariants(revenge = PapayooRevengeVariant(35)))
        val id = games.createGame(setup, 500)

        fun given(giver: Int, holder: Int) =
            round(100, 50, 100).copy(papayooGiver = seating[giver], papayooHolder = seating[holder])
        assertFailsWith<IllegalArgumentException> { games.addRound(id, round(100, 50, 100)) }
        games.addRound(id, given(0, 1))
        games.addRound(id, given(1, 0))
        assertEquals(235, game(id).progress.totals.getValue(seating[0]))

        games.replaceLastRound(id, given(2, 0))
        assertEquals(200, game(id).progress.totals.getValue(seating[0]))
        games.deleteLastRound(id)
        assertEquals(listOf(PapayooRevenge(seating[1], seating[0])), game(id).progress.nextRound.revenges)
    }
}
