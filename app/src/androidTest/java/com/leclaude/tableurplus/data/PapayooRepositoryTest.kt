package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultPapayooRepository
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameLifecycle
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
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

/** Parties de Papayoo enregistrées dans la vraie base, avec les tables communes. */
@RunWith(AndroidJUnit4::class)
class PapayooRepositoryTest {

    private lateinit var database: TableurPlusDatabase
    private lateinit var games: DefaultPapayooRepository
    private lateinit var seating: List<PlayerId>
    private lateinit var players: DefaultPlayerRepository

    private val variants = PapayooVariants(
        grandSlam = true,
        bet = PapayooBetVariant(PapayooBetPenalty.Fixed(points = 20)),
        passRotation = PapayooPassRotation.LeftRight(withNoPassRound = true),
    )

    @Before
    fun setUp() = runTest {
        database = inMemoryDatabase()
        val time = FakeTimeSource()
        players = DefaultPlayerRepository(database.playerDao(), time)
        seating = listOf("Camille", "Paul", "Julie").map { players.addPlayer(it).getOrThrow().id }
        games = DefaultPapayooRepository(database, time)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun round(a: Int, b: Int, c: Int, bets: Map<PlayerId, Int> = emptyMap()) = PapayooRoundInput(
        trickPoints = mapOf(seating[0] to a, seating[1] to b, seating[2] to c),
        papayooSuit = PapayooSuit.CLUBS,
        bets = bets,
    )

    private suspend fun game(id: Long): PapayooSavedGame = assertNotNull(games.observeGame(id).first())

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
    fun aCorrectedRoundKeepsItsOwnRules() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        games.addRound(id, round(100, 50, 100, bets = mapOf(seating[1] to 50)))
        // Les paris sont retirés pour la suite : la manche déjà jouée les accepte toujours.
        games.editGame(
            id,
            PapayooGameEdit(
                seating,
                PapayooVariants.NONE,
                seating[1],
                PapayooDealerRotation.CLOCKWISE,
                400,
                emptyMap(),
            ),
        )
        games.replaceLastRound(id, round(110, 40, 100, bets = mapOf(seating[1] to 40)))
        val corrected = game(id)
        assertEquals(0, corrected.progress.totals.getValue(seating[1]))
        assertEquals(300, corrected.records.single().target)
        assertEquals(1, corrected.changes.size)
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
    fun theRoundDraftIsKeptUntilTheRoundIsAdded() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        val draft = PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS, bets = mapOf(seating[0] to 50))
        games.saveDraft(id, draft)
        assertEquals(draft, game(id).draft)
        games.saveDraft(id, draft.copy(bets = mapOf(seating[1] to 20)))
        assertEquals(mapOf(seating[1] to 20), game(id).draft.bets)
        games.addRound(id, round(100, 50, 100))
        assertEquals(PapayooRoundDraft.EMPTY, game(id).draft)
    }

    @Test
    fun theRoundEntryIsKeptUntilTheRoundIsAdded() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        val entry = PapayooEntryDraft(
            detailed = true,
            trickPoints = mapOf(seating[0] to 0, seating[1] to 120),
            papayooHolder = seating[1],
            payooOneHolder = seating[0],
            payoos = mapOf(seating[1] to setOf(1, 7, 20), seating[2] to setOf(2)),
            detailPapayooHolder = seating[2],
            detailPlayer = seating[1],
        )
        games.saveEntry(id, entry)
        assertEquals(entry, game(id).entry)
        // Le début de manche s'enregistre à part, sans toucher à la fin.
        games.saveDraft(id, PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS))
        assertEquals(entry, game(id).entry)
        // Une copie ne reprend pas la manche en cours.
        assertEquals(PapayooEntryDraft.EMPTY, game(games.duplicateGame(id, null)).entry)
        // Changer la cible garde la saisie, changer le donneur l'efface.
        val edit = PapayooGameEdit(seating, variants, seating[0], PapayooDealerRotation.CLOCKWISE, 400, emptyMap())
        games.editGame(id, edit)
        assertEquals(entry, game(id).entry)
        games.editGame(id, edit.copy(nextDealer = seating[1]))
        assertEquals(PapayooEntryDraft.EMPTY, game(id).entry)

        games.saveEntry(id, entry)
        games.addRound(id, round(100, 50, 100))
        assertEquals(PapayooEntryDraft.EMPTY, game(id).entry)
    }

    @Test
    fun deletingARoundErasesTheEntryOfAPlayerWhoNoLongerPlays() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        games.addRound(id, round(100, 50, 100))
        games.saveEntry(id, PapayooEntryDraft(detailed = true, trickPoints = mapOf(seating[0] to 10)))
        games.deleteLastRound(id)
        assertEquals(mapOf(seating[0] to 10), game(id).entry.trickPoints)

        games.addRound(id, round(100, 50, 100))
        val sam = players.addPlayer("Sam").getOrThrow().id
        games.editGame(
            id,
            PapayooGameEdit(
                seating + sam,
                PapayooVariants.NONE,
                sam,
                PapayooDealerRotation.CLOCKWISE,
                300,
                mapOf(sam to 83),
            ),
        )
        games.saveEntry(id, PapayooEntryDraft(detailed = true, trickPoints = mapOf(sam to 10)))
        games.deleteLastRound(id)
        assertEquals(PapayooEntryDraft.EMPTY, game(id).entry)
    }

    @Test
    fun editingAGameStoresTheChangeForTheNextRound() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        games.addRound(id, round(100, 50, 100))
        val sam = players.addPlayer("Sam").getOrThrow().id
        val newSeating = seating + sam
        games.saveDraft(id, PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS, bets = mapOf(seating[0] to 50)))
        games.editGame(
            id,
            PapayooGameEdit(
                newSeating,
                PapayooVariants.NONE,
                sam,
                PapayooDealerRotation.COUNTERCLOCKWISE,
                400,
                mapOf(sam to 83),
            ),
        )

        val edited = game(id)
        val change = edited.changes.single()
        assertEquals(2, change.beforeRound)
        assertEquals(newSeating, change.setup.players)
        assertEquals(mapOf(sam to 83), change.arrivals)
        assertEquals(300 to 400, change.previousTarget to change.target)
        assertEquals(400, edited.target)
        assertEquals(sam, edited.progress.nextRound.dealer)
        // Joueurs changés pendant une manche commencée : son début est effacé.
        assertEquals(PapayooRoundDraft.EMPTY, edited.draft)

        games.addRound(
            id,
            PapayooRoundInput(trickPoints = mapOf(seating[0] to 50, seating[1] to 50, seating[2] to 50, sam to 100)),
        )
        assertEquals(83 + 100, game(id).progress.totals.getValue(sam))
        // Sam joue désormais : une manche à trois joueurs est refusée.
        assertFailsWith<IllegalArgumentException> {
            games.addRound(id, round(100, 50, 100))
        }
    }

    @Test
    fun changingOnlyVariantsDuringARoundKeepsItsStart() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        val draft = PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS, bets = mapOf(seating[0] to 50))
        games.saveDraft(id, draft)
        val edit =
            PapayooGameEdit(
                seating,
                variants.copy(grandSlam = false),
                seating[0],
                PapayooDealerRotation.CLOCKWISE,
                300,
                emptyMap(),
            )
        games.editGame(id, edit)
        assertEquals(draft, game(id).draft)
        games.editGame(id, edit.copy(variants = PapayooVariants.NONE))
        assertEquals(PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS), game(id).draft)
        // Retour aux paramètres d'origine : plus aucun changement.
        games.editGame(id, edit.copy(variants = variants))
        assertEquals(emptyList(), game(id).changes)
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
}
