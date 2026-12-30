package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultCounterRepository
import com.leclaude.tableurplus.data.repository.DefaultGameRepository
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.data.repository.DefaultSkyjoRepository
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.counter.rules.CounterEndChange
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.repository.CounterNameError
import com.leclaude.tableurplus.domain.repository.CounterUse
import com.leclaude.tableurplus.testing.assertRefused
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Compteurs et leurs parties, enregistrés dans la vraie base, avec les tables communes. */
@RunWith(AndroidJUnit4::class)
class CounterRepositoryTest {

    private lateinit var database: TableurPlusDatabase
    private lateinit var counters: DefaultCounterRepository
    private lateinit var seating: List<PlayerId>

    private val belote = Counter(0, "Belote", "four_leaf_clover", ScoreOrder.HIGHEST_WINS, CounterEnd.Target(1000))
    private val golf = Counter(0, "Golf", "fox", ScoreOrder.LOWEST_WINS, CounterEnd.RoundCount(3))

    @Before
    fun setUp() = runTest {
        database = inMemoryDatabase()
        val time = FakeTimeSource()
        val players = DefaultPlayerRepository(database.playerDao(), time)
        seating = listOf("Camille", "Paul", "Julie").map { players.addPlayer(it).getOrThrow().id }
        counters = DefaultCounterRepository(database, time)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun round(vararg points: Int) = seating.zip(points.toList()).toMap()

    private suspend fun create(counter: Counter) = counters.createCounter(counter).getOrThrow()

    /** Partie de l'exemple 1 de docs/REGLES.md, terminée par sa deuxième manche. */
    private suspend fun example1(counterId: Long): Long {
        val id = counters.createGame(counterId, seating, CounterEnd.Target(1000))
        counters.addRound(id, round(950, 980, 400))
        counters.addRound(id, round(60, 60, 100))
        return id
    }

    private suspend fun game(id: Long): CounterSavedGame = assertNotNull(counters.observeGame(id).first())

    private suspend fun all() = counters.observeCounters().first()

    private suspend fun totals(id: Long) = seating.map { game(id).progress.totals[it] }

    @Test
    fun aCounterKeepsItsSettings() = runTest {
        val manual = Counter(0, "Tarot", "cat", ScoreOrder.HIGHEST_WINS, CounterEnd.Manual)
        val expected = listOf(manual, golf, belote).reversed().map { it.copy(id = create(it)) }
        assertEquals(expected.reversed().map { CounterUse(it, games = 0) }, all())
    }

    @Test
    fun aCounterNameIsCleanedAndUnique() = runTest {
        val id = create(belote.copy(name = "  Belote   à trois "))
        assertEquals("Belote à trois", all().single().counter.name)
        assertIs<CounterNameError.Blank>(counters.createCounter(belote.copy(name = " ")).exceptionOrNull())
        listOf("BELOTE À TROIS", "Papayoo", "skyjo").forEach { name ->
            assertIs<CounterNameError.AlreadyUsed>(counters.createCounter(belote.copy(name = name)).exceptionOrNull())
        }
        assertEquals(1, all().size)

        // Un compteur peut reprendre son propre nom, pas celui d'un autre.
        assertTrue(counters.updateCounter(belote.copy(id = id, name = "belote à trois")).isSuccess)
        val other = create(golf)
        val renamed = counters.updateCounter(golf.copy(id = other, name = "Belote à trois"))
        assertIs<CounterNameError.AlreadyUsed>(renamed.exceptionOrNull())
        assertRefused("Icône inconnue") { counters.createCounter(belote.copy(name = "Tarot", icon = "inconnue")) }
    }

    @Test
    fun theOrderOfAUsedCounterIsLocked() = runTest {
        val id = create(belote)
        assertTrue(counters.updateCounter(belote.copy(id = id, order = ScoreOrder.LOWEST_WINS)).isSuccess)
        assertTrue(counters.updateCounter(belote.copy(id = id)).isSuccess)
        val gameId = example1(id)

        assertRefused("ne change plus") {
            counters.updateCounter(belote.copy(id = id, order = ScoreOrder.LOWEST_WINS))
        }
        val changed = Counter(id, "Belote coinchée", "cat", ScoreOrder.HIGHEST_WINS, CounterEnd.Manual)
        assertTrue(counters.updateCounter(changed).isSuccess)
        // Nom et icône suivent dans la partie ; sa fin reste celle qu'elle avait.
        assertEquals(changed, game(gameId).counter)
        assertEquals(CounterEnd.Target(1000), game(gameId).end)
        assertEquals(listOf(CounterUse(changed, games = 1)), all())
    }

    @Test
    fun onlyAnUnusedCounterCanBeDeleted() = runTest {
        val id = create(belote)
        val gameId = example1(id)
        assertFalse(counters.deleteCounter(id))
        assertEquals(1, all().size)
        DefaultGameRepository(database).deleteGame(gameId)
        assertTrue(counters.deleteCounter(id))
        assertEquals(emptyList(), all())
    }

    @Test
    fun theLastUsedCounterComesFirst() = runTest {
        val first = create(belote)
        val second = create(golf)
        assertEquals(listOf(second, first), all().map { it.counter.id })
        example1(first)
        example1(first)
        assertEquals(listOf(first to 2, second to 0), all().map { it.counter.id to it.games })
        example1(second)
        assertEquals(listOf(second to 1, first to 2), all().map { it.counter.id to it.games })
    }

    @Test
    fun theGameEndsAtTheTarget() = runTest {
        val id = example1(create(belote))
        assertEquals(listOf<Int?>(1010, 1040, 500), totals(id))
        assertFalse(assertNotNull(game(id).finish).manual)
        assertEquals(setOf(seating[1]), game(id).progress.winners)
        assertRefused("est terminée") { counters.addRound(id, round(1, 2, 3)) }
        assertRefused("est terminée") { counters.changeEnd(id, CounterEnd.Manual) }
        assertEquals(listOf(id), counters.observeGames().first().map { it.id })
        assertNull(DefaultSkyjoRepository(database, FakeTimeSource()).observeGame(id).first())
    }

    /** Exemple 6 de docs/REGLES.md. */
    @Test
    fun correctingOrDeletingTheLastRoundReopensTheGame() = runTest {
        val id = example1(create(belote))
        counters.replaceLastRound(id, round(40, 10, 100))
        assertEquals(listOf<Int?>(990, 990, 500), totals(id))
        assertFalse(game(id).isFinished)
        counters.replaceLastRound(id, round(60, 60, 100))
        assertTrue(game(id).isFinished)
        counters.deleteLastRound(id)
        assertEquals(listOf<Int?>(950, 980, 400), totals(id))
        assertFalse(game(id).isFinished)
        counters.deleteLastRound(id)
        assertRefused("aucune manche") { counters.deleteLastRound(id) }
        assertRefused("aucune manche") { counters.replaceLastRound(id, round(1, 2, 3)) }
    }

    @Test
    fun invalidRoundsAndPlayersAreRefused() = runTest {
        val counter = create(belote)
        val id = counters.createGame(counter, seating, CounterEnd.Manual)
        assertRefused("Score manquant") { counters.addRound(id, round(5, 20)) }
        assertRefused("hors limites") { counters.addRound(id, round(5, 20, 10_000)) }
        counters.addRound(id, round(0, -9999, 9999))
        assertRefused("hors limites") { counters.replaceLastRound(id, round(5, 20, 10_000)) }
        assertEquals(listOf(round(0, -9999, 9999)), game(id).records.map { it.scores })
        assertRefused("Nombre de joueurs") { counters.createGame(counter, seating.take(1), CounterEnd.Manual) }
        assertRefused("introuvable") { counters.createGame(99, seating, CounterEnd.Manual) }
        assertEquals(1, counters.observeGames().first().size)
    }

    @Test
    fun theDraftIsKeptUntilTheRoundIsAdded() = runTest {
        val id = counters.createGame(create(belote), seating, CounterEnd.Manual)
        val draft = CounterRoundDraft(mapOf(seating[1] to -135, seating[0] to 0))
        counters.saveDraft(id, draft)
        assertEquals(draft, game(id).draft)
        val smaller = CounterRoundDraft(mapOf(seating[1] to 4))
        counters.saveDraft(id, smaller)
        assertEquals(smaller, game(id).draft)
        assertRefused("pas en jeu") { counters.saveDraft(id, CounterRoundDraft(mapOf(PlayerId(99) to 1))) }
        counters.addRound(id, round(5, 6, 7))
        assertEquals(CounterRoundDraft.EMPTY, game(id).draft)
    }

    @Test
    fun theEndOfARunningGameCanChange() = runTest {
        val id = counters.createGame(create(belote), seating, CounterEnd.Target(1000))
        counters.addRound(id, round(950, 980, 400))
        assertRefused("Fin déjà atteinte") { counters.changeEnd(id, CounterEnd.Target(980)) }
        counters.changeEnd(id, CounterEnd.Target(1500))
        counters.changeEnd(id, CounterEnd.RoundCount(2))
        assertEquals(listOf(CounterEndChange(2, CounterEnd.RoundCount(2))), game(id).changes)
        assertEquals(CounterEnd.RoundCount(2), game(id).progress.setup.end)

        // Revenir à la fin d'avant supprime le changement.
        counters.changeEnd(id, CounterEnd.Target(1000))
        assertEquals(emptyList(), game(id).changes)

        counters.changeEnd(id, CounterEnd.RoundCount(2))
        counters.addRound(id, round(60, 60, 100))
        assertTrue(game(id).isFinished)
        counters.deleteLastRound(id)
        assertEquals(1, game(id).changes.size)
        counters.deleteLastRound(id)
        assertEquals(CounterEnd.Target(1000), game(id).progress.setup.end)
    }

    @Test
    fun aGameIsFinishedByHandAfterARound() = runTest {
        val id = counters.createGame(create(golf), seating, CounterEnd.RoundCount(3))
        assertRefused("aucune manche") { counters.finishGame(id) }
        counters.addRound(id, round(1, 2, 3))
        counters.finishGame(id)
        assertTrue(assertNotNull(game(id).finish).manual)
        assertEquals(setOf(seating[0]), game(id).progress.winners)

        // Arrêtée à la main : elle reprend telle quelle.
        counters.resumeGame(id)
        assertFalse(game(id).isFinished)
        assertEquals(CounterEnd.RoundCount(3), game(id).progress.setup.end)
        assertRefused("déjà en cours") { counters.resumeGame(id) }
    }

    /** Exemple 7 de docs/REGLES.md. */
    @Test
    fun aGameThatReachedItsEndNeedsANewOne() = runTest {
        val id = example1(create(belote))
        assertRefused("Fin déjà atteinte") { counters.resumeGame(id) }
        assertRefused("Fin déjà atteinte") { counters.duplicateGame(id, CounterEnd.Target(1040)) }
        assertEquals(1, counters.observeGames().first().size)

        val copy = game(counters.duplicateGame(id, CounterEnd.Target(1041)))
        assertEquals(id, copy.sourceGameId)
        assertEquals(listOf(true, true), copy.records.map { it.inherited })
        assertEquals(CounterEnd.Target(1041), copy.progress.setup.end)
        assertFalse(copy.isFinished)
        assertTrue(copy.createdAt > game(id).createdAt)
        assertTrue(game(id).isFinished)

        counters.resumeGame(id, CounterEnd.Manual)
        assertEquals(CounterEnd.Manual, game(id).progress.setup.end)
        counters.addRound(id, round(9999, 0, 0))
        assertFalse(game(id).isFinished)
    }

    @Test
    fun aFinishedGameKeepsItsDate() = runTest {
        val id = example1(create(belote))
        val finish = game(id).finish
        counters.replaceLastRound(id, round(70, 60, 100))
        assertEquals(finish, game(id).finish)
        assertIs<CounterFinishState>(finish)
        val used = game(id).lastActivityAt
        counters.touchGame(id)
        assertTrue(game(id).lastActivityAt > used)
    }
}
