package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.data.repository.DefaultSkullKingRepository
import com.leclaude.tableurplus.data.repository.DefaultSkyjoRepository
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.testing.assertRefused
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Parties de Skull King, enregistrées dans la vraie base, avec les tables communes. */
@RunWith(AndroidJUnit4::class)
class SkullKingRepositoryTest {

    private lateinit var database: TableurPlusDatabase
    private lateinit var games: DefaultSkullKingRepository
    private lateinit var seating: List<PlayerId>

    private val allVariants = SkullKingVariants(keptBonus = true, kraken = true, whiteWhale = true, loot = true)

    @Before
    fun setUp() = runTest {
        database = inMemoryDatabase()
        val time = FakeTimeSource()
        val players = DefaultPlayerRepository(database.playerDao(), time)
        seating = listOf("Camille", "Paul", "Julie").map { players.addPlayer(it).getOrThrow().id }.shuffledSeats()
        games = DefaultSkullKingRepository(database, time)
    }

    /** Ordre à table différent de celui des identifiants. */
    private fun List<PlayerId>.shuffledSeats() = listOf(this[2], this[0], this[1])

    @After
    fun tearDown() {
        database.close()
    }

    private fun line(bid: Int, tricks: Int, bonus: Int = 0) = SkullKingPlayerRound(bid, tricks, bonus)

    private fun round(vararg lines: SkullKingPlayerRound) = SkullKingRoundInput(seating.zip(lines).toMap())

    /** Manche que le premier joueur remporte entièrement, avec une mise réussie. */
    private fun sweep(cards: Int) = round(line(cards, cards), line(0, 0), line(1, 0))

    private suspend fun create(variants: SkullKingVariants = SkullKingVariants()) =
        games.createGame(SkullKingGameSetup(seating, firstDealer = seating[1], variants))

    private suspend fun played(rounds: Int): Long {
        val id = create()
        (1..rounds).forEach { games.addRound(id, sweep(it)) }
        return id
    }

    private suspend fun game(id: Long): SkullKingSavedGame = assertNotNull(games.observeGame(id).first())

    private suspend fun totals(id: Long) = seating.map { game(id).progress.totals[it] }

    @Test
    fun aGameKeepsItsSettingsAndRounds() = runTest {
        val id = create(allVariants)
        val first = round(line(1, 0), line(0, 0, 20), line(1, 0)).copy(krakenTrick = true)
        val second = round(line(1, 1, 60), line(1, 0), line(0, 0)).copy(whaleTrick = true)
        games.addRound(id, first)
        games.addRound(id, second)
        val saved = game(id)
        assertEquals(SkullKingGameSetup(seating, seating[1], allVariants), saved.setup)
        assertEquals(listOf(first, second), saved.records.map { it.input })
        assertEquals(listOf(1, 2), saved.records.map { it.cards })
        assertEquals(listOf<Int?>(-10 + 80, 30 - 10, -10 + 20), totals(id))
        assertEquals(10, saved.roundCount)
        assertEquals(listOf(id), games.observeGames().first().map { it.id })
        assertNull(DefaultSkyjoRepository(database, FakeTimeSource()).observeGame(id).first())

        // Chaque variante a sa colonne.
        listOf(
            SkullKingVariants(keptBonus = true),
            SkullKingVariants(kraken = true),
            SkullKingVariants(whiteWhale = true),
            SkullKingVariants(loot = true),
        ).forEach { assertEquals(it, game(create(it)).setup.variants) }
    }

    @Test
    fun theGameEndsAfterTenRounds() = runTest {
        val id = played(9)
        assertFalse(game(id).isFinished)
        games.addRound(id, sweep(10))
        val finish = assertNotNull(game(id).finish)
        assertFalse(finish.manual)
        // 20 points par pli : 55 plis ; 10 par carte ; 10 perdus par manche.
        assertEquals(listOf<Int?>(1100, 550, -100), totals(id))
        assertRefused("est terminée") { games.addRound(id, sweep(10)) }
        assertRefused("est terminée") { games.saveDraft(id, SkullKingRoundDraft.EMPTY) }

        games.replaceLastRound(id, round(line(9, 9), line(1, 1), line(0, 0)))
        assertEquals(finish, game(id).finish)
        assertEquals(listOf<Int?>(900 + 180, 450 + 20, -90 + 100), totals(id))
        assertEquals(10, game(id).records.last().cards)
    }

    @Test
    fun aTieBreakAddsARoundThatCanBeDeleted() = runTest {
        val id = played(10)
        games.resumeGame(id)
        assertFalse(game(id).isFinished)
        assertEquals(11, game(id).roundCount)
        games.addRound(id, sweep(10))
        assertTrue(game(id).isFinished)
        assertEquals(11, game(id).records.size)

        games.deleteLastRound(id)
        assertFalse(game(id).isFinished)
        assertEquals(11, game(id).roundCount)
        games.deleteLastRound(id)
        assertEquals(10, game(id).roundCount)
        assertEquals(9, game(id).records.size)
        games.addRound(id, sweep(10))
        assertTrue(game(id).isFinished)
    }

    @Test
    fun aGameIsFinishedByHandAfterARoundThenResumed() = runTest {
        val id = create()
        assertRefused("aucune manche") { games.finishGame(id) }
        assertRefused("aucune manche") { games.deleteLastRound(id) }
        assertRefused("aucune manche") { games.replaceLastRound(id, sweep(1)) }
        games.addRound(id, sweep(1))
        games.finishGame(id)
        assertTrue(assertNotNull(game(id).finish).manual)
        games.resumeGame(id)
        assertFalse(game(id).isFinished)
        assertEquals(10, game(id).roundCount)
        assertRefused("déjà en cours") { games.resumeGame(id) }
    }

    @Test
    fun impossibleRoundsAreRefused() = runTest {
        val id = played(1)
        assertRefused("WrongTrickTotal") { games.addRound(id, sweep(1)) }
        assertRefused("LostTrickNotAllowed") { games.addRound(id, sweep(1).copy(krakenTrick = true)) }
        assertRefused("InvalidBonus") { games.replaceLastRound(id, round(line(0, 1, 10), line(0, 0), line(0, 0))) }
        assertRefused("PlayersMismatch") { games.addRound(id, round(line(2, 2))) }
        assertRefused("introuvable") { games.addRound(99, sweep(1)) }
        assertEquals(listOf(sweep(1)), game(id).records.map { it.input })
    }

    @Test
    fun theDraftIsKeptUntilTheRoundIsAddedOrDeleted() = runTest {
        val id = played(2)
        assertEquals(SkullKingRoundDraft.EMPTY, game(id).draft)
        val bids = SkullKingRoundDraft(bids = mapOf(seating[1] to 3, seating[0] to 0))
        games.saveDraft(id, bids)
        assertEquals(bids, game(id).draft)
        val drafts = listOf(
            bids.copy(bidsConfirmed = true, tricks = mapOf(seating[1] to 0)),
            bids.copy(bidsConfirmed = true, bonuses = mapOf(seating[2] to 40), krakenTrick = true),
            bids.copy(bidsConfirmed = true, whaleTrick = true),
        )
        drafts.forEach {
            games.saveDraft(id, it)
            assertEquals(it, game(id).draft)
        }
        assertRefused("absent de la partie") { games.saveDraft(id, bids.copy(bids = mapOf(PlayerId(99) to 1))) }
        assertRefused("Saisie au-delà") { games.saveDraft(id, bids.copy(bids = mapOf(seating[0] to 4))) }
        assertRefused("Saisie au-delà") { games.saveDraft(id, bids.copy(tricks = mapOf(seating[0] to 4))) }
        assertEquals(drafts.last(), game(id).draft)

        games.deleteLastRound(id)
        assertEquals(SkullKingRoundDraft.EMPTY, game(id).draft)
        games.saveDraft(id, SkullKingRoundDraft(bids = mapOf(seating[0] to 2), bidsConfirmed = true))
        games.addRound(id, sweep(2))
        assertEquals(SkullKingRoundDraft.EMPTY, game(id).draft)
    }

    @Test
    fun aCopyContinuesAloneWithTheSameSettings() = runTest {
        val id = create(allVariants)
        games.addRound(
            id,
            sweep(1).copy(players = round(line(0, 0), line(0, 0), line(1, 0)).players, whaleTrick = true),
        )
        val copy = game(games.duplicateGame(id))
        assertEquals(id, copy.sourceGameId)
        assertEquals(game(id).setup, copy.setup)
        assertEquals(game(id).records.map { it.copy(inherited = true) }, copy.records)
        assertTrue(copy.createdAt > game(id).createdAt)
        games.addRound(copy.id, sweep(2))
        assertEquals(listOf(true, false), game(copy.id).records.map { it.inherited })
        assertEquals(1, game(id).records.size)

        val full = played(10)
        val longer = game(games.duplicateGame(full))
        assertFalse(longer.isFinished)
        assertEquals(11, longer.roundCount)
        assertTrue(game(full).isFinished)
    }

    @Test
    fun openingAGameMakesItTheLastUsed() = runTest {
        val id = played(1)
        val used = game(id).lastActivityAt
        games.touchGame(id)
        assertTrue(game(id).lastActivityAt > used)
    }
}
