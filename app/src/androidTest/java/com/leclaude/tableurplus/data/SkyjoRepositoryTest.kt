package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultPapayooRepository
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.data.repository.DefaultSkyjoRepository
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEdit
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameLifecycle
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Parties de Skyjo enregistrées dans la vraie base, avec les tables communes. */
@RunWith(AndroidJUnit4::class)
class SkyjoRepositoryTest {

    private lateinit var database: TableurPlusDatabase
    private lateinit var games: DefaultSkyjoRepository
    private lateinit var players: DefaultPlayerRepository
    private lateinit var seating: List<PlayerId>

    private val classic = SkyjoGameMode.CLASSIC.settings
    private val withKit = SkyjoGameSettings(variants = SkyjoVariants(rescueKit = true))

    @Before
    fun setUp() = runTest {
        database = inMemoryDatabase()
        val time = FakeTimeSource()
        players = DefaultPlayerRepository(database.playerDao(), time)
        seating = listOf("Camille", "Paul", "Julie").map { players.addPlayer(it).getOrThrow().id }
        games = DefaultSkyjoRepository(database, time)
    }

    @After
    fun tearDown() {
        database.close()
    }

    /** Manche fermée par le premier joueur. */
    private fun round(vararg cards: Int) = SkyjoRoundInput(seating.zip(cards.toList()).toMap(), closer = seating[0])

    private suspend fun newGame(players: List<PlayerId>, settings: SkyjoGameSettings) =
        games.createGame(SkyjoGameSetup(players, settings))

    private suspend fun game(id: Long): SkyjoSavedGame = assertNotNull(games.observeGame(id).first())

    private suspend fun totals(id: Long) = seating.map { game(id).progress.totals[it] }

    @Test
    fun aNewGameKeepsItsSettingsAndIsNotAPapayooGame() = runTest {
        val order = listOf(seating[2], seating[0])
        val id = newGame(order, SkyjoGameMode.SURVIVAL.settings)
        assertEquals(SkyjoGameSetup(order, SkyjoGameMode.SURVIVAL.settings), game(id).setup)
        val papayoo = DefaultPapayooRepository(database, FakeTimeSource())
        assertEquals(emptyList(), papayoo.observeGames().first())
        assertNull(papayoo.observeGame(id).first())
    }

    @Test
    fun theDraftIsKeptUntilTheRoundIsAdded() = runTest {
        val id = newGame(seating, classic)
        val draft = SkyjoRoundDraft(mapOf(seating[1] to -3, seating[0] to 12), closer = seating[2])
        games.saveDraft(id, draft)
        assertEquals(draft, game(id).draft)
        val smaller = SkyjoRoundDraft(mapOf(seating[1] to 4))
        games.saveDraft(id, smaller)
        assertEquals(smaller, game(id).draft)
        assertFailsWith<IllegalArgumentException> { games.saveDraft(id, SkyjoRoundDraft(closer = PlayerId(99))) }
        games.addRound(id, round(5, 6, 7))
        assertEquals(SkyjoRoundDraft.EMPTY, game(id).draft)
    }

    @Test
    fun theGameEndsAtTheLimit() = runTest {
        val id = newGame(seating, classic)
        games.addRound(id, round(5, 60, 20))
        assertFalse(game(id).isFinished)
        games.addRound(id, round(5, 40, 20))
        val saved = game(id)
        assertFalse(assertNotNull(saved.finish).manual)
        assertEquals(setOf(seating[0]), saved.progress.winners)
        assertFailsWith<IllegalArgumentException> { games.addRound(id, round(1, 2, 3)) }
    }

    @Test
    fun invalidRoundsAreRefused() = runTest {
        val id = newGame(seating, classic)
        assertFailsWith<IllegalArgumentException> { games.addRound(id, round(5, 143, 20)) }
        assertFailsWith<IllegalArgumentException> { games.addRound(id, round(5, 20)) }
        assertTrue(game(id).records.isEmpty())
    }

    @Test
    fun correctingOrDeletingTheLastRoundRecomputesTheEnd() = runTest {
        val id = newGame(seating, classic)
        assertFailsWith<IllegalArgumentException> { games.deleteLastRound(id) }
        games.addRound(id, round(5, 60, 20))
        games.addRound(id, round(5, 40, 20))
        assertTrue(game(id).isFinished)

        games.replaceLastRound(id, round(5, 30, 20))
        assertFalse(game(id).isFinished)
        assertEquals(listOf<Int?>(10, 90, 40), totals(id))

        games.deleteLastRound(id)
        assertEquals(listOf<Int?>(5, 60, 20), totals(id))
    }

    @Test
    fun usedKitsAreKeptUntilTheRoundIsAdded() = runTest {
        val id = newGame(seating, withKit)
        games.addRound(id, round(5, 30, 20))
        assertEquals(setOf(seating[1]), game(id).progress.kitHolders)
        assertFailsWith<IllegalArgumentException> { games.setKitUsed(id, seating[0], used = true) }

        games.setKitUsed(id, seating[1], used = true)
        games.setKitUsed(id, seating[1], used = true)
        assertEquals(setOf(seating[1]), game(id).usedKits)
        games.setKitUsed(id, seating[1], used = false)
        assertEquals(emptySet(), game(id).usedKits)

        games.setKitUsed(id, seating[1], used = true)
        games.addRound(id, round(5, 3, 20))
        assertEquals(emptySet(), game(id).usedKits)
    }

    @Test
    fun aGameCanBeFinishedEarlyAndResumed() = runTest {
        val id = newGame(seating, classic)
        games.addRound(id, round(5, 60, 20))
        games.finishGame(id)
        assertTrue(assertNotNull(game(id).finish).manual)
        games.resumeGame(id)
        assertNull(game(id).finish)
        assertEquals(emptyList(), game(id).changes)
    }

    @Test
    fun resumingAFinishedGameNeedsAFartherEnd() = runTest {
        val id = newGame(seating, SkyjoGameSettings(SkyjoGameEnd.RoundCount(1)))
        games.addRound(id, round(5, 60, 20))
        assertFailsWith<IllegalArgumentException> { games.resumeGame(id) }
        assertFailsWith<IllegalArgumentException> { games.resumeGame(id, SkyjoGameEnd.RoundCount(1)) }
        assertTrue(game(id).isFinished)
        games.resumeGame(id, SkyjoGameEnd.RoundCount(4))
        val resumed = game(id)
        assertFalse(resumed.isFinished)
        assertEquals(SkyjoGameEnd.RoundCount(4), resumed.progress.setup.settings.end)
        assertEquals(SkyjoGameEnd.RoundCount(1), resumed.progress.rounds.single().rules.settings.end)
    }

    @Test
    fun editingAGameStoresTheChangeForTheNextRound() = runTest {
        val id = newGame(seating, classic)
        games.addRound(id, round(5, 60, 25))
        val sam = players.addPlayer("Sam").getOrThrow().id
        val table = listOf(sam, seating[0], seating[1])
        games.editGame(id, SkyjoGameEdit(table, SkyjoGameSettings(SkyjoGameEnd.PointLimit(150)), mapOf(sam to 30)))

        val edited = game(id)
        assertEquals(2, edited.changes.single().beforeRound)
        assertEquals(table, edited.progress.nextRound.players)
        assertEquals(mapOf(seating[2] to 25), edited.progress.departed)
        // Julie est partie : une manche avec elle est refusée.
        assertFailsWith<IllegalArgumentException> { games.addRound(id, round(5, 6, 7)) }
        games.addRound(id, SkyjoRoundInput(mapOf(sam to 1, seating[0] to 10, seating[1] to 45), closer = sam))
        assertEquals(mapOf(sam to 31, seating[0] to 15, seating[1] to 105), game(id).progress.totals)
        assertFalse(game(id).isFinished)
    }

    @Test
    fun undoingAnEditOrDeletingItsRoundRemovesTheChange() = runTest {
        val id = newGame(seating, classic)
        games.addRound(id, round(5, 60, 25))
        val edit = SkyjoGameEdit(seating, SkyjoGameSettings(SkyjoGameEnd.PointLimit(150)))
        games.editGame(id, edit)
        games.editGame(id, edit.copy(settings = classic))
        assertEquals(emptyList(), game(id).changes)
        games.editGame(id, edit)
        games.deleteLastRound(id)
        assertEquals(emptyList(), game(id).changes)
    }

    @Test
    fun duplicateCopiesRoundsAndChanges() = runTest {
        val id = newGame(seating, classic)
        games.addRound(id, round(5, 60, 25))
        games.editGame(id, SkyjoGameEdit(seating, SkyjoGameSettings(SkyjoGameEnd.PointLimit(110))))
        games.addRound(id, round(5, 50, 25))
        assertTrue(game(id).isFinished)
        assertFailsWith<IllegalArgumentException> { games.duplicateGame(id) }
        // La copie refusée n'a rien laissé.
        assertEquals(1, games.observeGames().first().size)

        val copyId = games.duplicateGame(id, SkyjoGameEnd.PointLimit(200))
        val copy = game(copyId)
        assertEquals(id, copy.sourceGameId)
        assertEquals(listOf(2, 3), copy.changes.map { it.beforeRound })
        assertEquals(200, copy.progress.setup.settings.pointLimit)
        assertEquals(listOf(true, true), copy.records.map { it.inherited })
        assertEquals(game(id).progress.totals, copy.progress.totals)
        assertTrue(game(id).isFinished)
        assertEquals(listOf(copyId, id), games.observeGames().first().map { it.id })
    }

    @Test
    fun playingAGameMakesItTheCurrentOne() = runTest {
        val first = newGame(seating, classic)
        val second = newGame(seating, classic)

        suspend fun current() = SkyjoGameLifecycle.current(games.observeGames().first())?.id
        assertEquals(second, current())
        games.addRound(first, round(5, 20, 25))
        assertEquals(first, current())
        games.touchGame(second)
        assertEquals(second, current())
    }
}
