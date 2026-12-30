package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultCounterRepository
import com.leclaude.tableurplus.data.repository.DefaultGameRepository
import com.leclaude.tableurplus.data.repository.DefaultPapayooRepository
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.data.repository.DefaultSeriesRepository
import com.leclaude.tableurplus.data.repository.DefaultSkyjoRepository
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.repository.SeriesNameError
import com.leclaude.tableurplus.domain.series.SeriesChoice
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.testing.assertRefused
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Séries : une partie peut être dans plusieurs, une série sans partie disparaît. */
@RunWith(AndroidJUnit4::class)
class SeriesRepositoryTest {

    private lateinit var database: TableurPlusDatabase
    private lateinit var skyjo: DefaultSkyjoRepository
    private lateinit var series: DefaultSeriesRepository
    private lateinit var players: List<PlayerId>

    @Before
    fun setUp() = runTest {
        database = inMemoryDatabase()
        val time = FakeTimeSource()
        val repository = DefaultPlayerRepository(database.playerDao(), time)
        players = listOf("Camille", "Paul", "Julie").map { repository.addPlayer(it).getOrThrow().id }
        skyjo = DefaultSkyjoRepository(database, time)
        series = DefaultSeriesRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun skyjoGame() = skyjo.createGame(SkyjoGameSetup(players, SkyjoGameMode.CLASSIC.settings))

    private suspend fun papayooGame() = DefaultPapayooRepository(database, FakeTimeSource())
        .createGame(PapayooGameSetup(players, PapayooVariants.NONE), target = 350)

    private suspend fun all() = series.observeSeries().first()

    private suspend fun content() = all().associate { it.name to it.gameIds }

    @Test
    fun aGameCanBeInSeveralSeriesOfItsOwnGame() = runTest {
        val (first, second) = listOf(skyjoGame(), skyjoGame())
        series.setSeries(first, SeriesChoice(created = listOf(" Réveillon ", "Vacances")))
        val evening = all().first { it.name == "Réveillon" }.id
        // Même nom, à une majuscule accentuée près : la même série.
        series.setSeries(second, SeriesChoice(existing = setOf(evening), created = listOf("RÉVEILLON")))
        assertEquals(mapOf("Réveillon" to setOf(first, second), "Vacances" to setOf(first)), content())

        // Un autre jeu a ses propres séries, même de même nom.
        val papayoo = papayooGame()
        assertRefused("autre jeu") { series.setSeries(papayoo, SeriesChoice(existing = setOf(evening))) }
        assertRefused("autre jeu") { series.addGames(evening, setOf(papayoo)) }
        series.setSeries(papayoo, SeriesChoice(created = listOf("Réveillon")))
        assertEquals(setOf(papayoo), all().single { it.game == PlayedGame(GameType.PAPAYOO) }.gameIds)
    }

    @Test
    fun eachCounterHasItsOwnSeries() = runTest {
        val counters = DefaultCounterRepository(database, FakeTimeSource())
        val games = listOf("Belote", "Tarot").map { name ->
            val counter = Counter(0, name, "four_leaf_clover", ScoreOrder.HIGHEST_WINS, CounterEnd.Manual)
            counters.createGame(counters.createCounter(counter).getOrThrow(), players, CounterEnd.Manual)
        }
        // Même nom de série pour deux compteurs et pour le Skyjo : trois séries.
        (games + skyjoGame()).forEach { series.setSeries(it, SeriesChoice(created = listOf("Réveillon", "Vacances"))) }
        val rows = database.seriesDao().getAll()
        assertEquals(6, rows.size)
        val (belote, tarot) = games.map { game -> rows.filter { row -> row.games.any { it.gameId == game } } }

        assertRefused("autre jeu") { series.addGames(belote.first().series.id, setOf(games[1])) }
        assertRefused("autre jeu") {
            series.setSeries(games[1], SeriesChoice(existing = setOf(belote.first().series.id)))
        }
        // Le nom pris est cherché dans le même compteur seulement.
        assertTrue(series.rename(belote.first().series.id, "Été").isSuccess)
        assertTrue(series.rename(tarot.first().series.id, "été").isSuccess)
        assertIs<SeriesNameError.AlreadyUsed>(series.rename(tarot.last().series.id, "Été").exceptionOrNull())
    }

    @Test
    fun aSeriesDisappearsWithItsLastGame() = runTest {
        val (first, second) = listOf(skyjoGame(), skyjoGame())
        series.setSeries(first, SeriesChoice(created = listOf("Réveillon")))
        val id = all().single().id
        series.addGames(id, setOf(first, second))
        series.removeGame(id, first)
        assertEquals(mapOf("Réveillon" to setOf(second)), content())
        DefaultGameRepository(database).deleteGame(second)
        assertTrue(all().isEmpty())
    }

    @Test
    fun deletingASeriesKeepsItsGamesAndACopyStaysOut() = runTest {
        val game = skyjoGame()
        series.setSeries(game, SeriesChoice(created = listOf("Réveillon")))
        skyjo.duplicateGame(game, null)
        assertEquals(setOf(game), all().single().gameIds)
        series.delete(all().single().id)
        assertTrue(all().isEmpty())
        assertEquals(2, skyjo.observeGames().first().size)
    }

    @Test
    fun aSeriesNameIsCheckedLikeAPlayerName() = runTest {
        series.setSeries(skyjoGame(), SeriesChoice(created = listOf("Réveillon", "Vacances")))
        val id = all().first { it.name == "Réveillon" }.id
        assertIs<SeriesNameError.Blank>(series.rename(id, " ").exceptionOrNull())
        assertIs<SeriesNameError.AlreadyUsed>(series.rename(id, "vacances").exceptionOrNull())
        assertTrue(series.rename(id, "réveillon  2026").isSuccess)
        assertEquals(setOf("réveillon 2026", "Vacances"), content().keys)
    }
}
