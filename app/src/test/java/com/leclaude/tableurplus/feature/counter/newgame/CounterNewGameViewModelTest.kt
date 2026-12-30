package com.leclaude.tableurplus.feature.counter.newgame

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.rules.CounterEndChange
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.repository.CounterUse
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.feature.newgame.MissingChoice
import com.leclaude.tableurplus.feature.newgame.NewGameSeries
import com.leclaude.tableurplus.feature.newgame.NewGameStart
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.CounterGames.belote
import com.leclaude.tableurplus.testing.CounterGames.golf
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSeriesRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.assertReported
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CounterNewGameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()
    private val players = FakePlayerRepository(SampleGames.players)
    private val series = FakeSeriesRepository(game = PlayedGame(GameType.COUNTER, belote.id))

    /** Partie de Belote à trois, dont la fin a changé en cours de route. */
    private val last = CounterGames.game(CounterGames.round(10, 20, 30)).copy(
        id = 5,
        lastActivityAt = 50,
        changes = listOf(CounterEndChange(beforeRound = 2, end = CounterEnd.Target(400))),
    )
    private val older = CounterGames.game(playerCount = 2).copy(id = 4, lastActivityAt = 40, end = CounterEnd.Manual)
    private val counters = FakeCounterRepository(
        listOf(CounterUse(belote, games = 2), CounterUse(golf, games = 0)),
        listOf(last, older),
    )

    private fun viewModel(repository: FakeCounterRepository = counters, arguments: Map<String, Any> = emptyMap()) =
        CounterNewGameViewModel(SavedStateHandle(arguments), players, repository, series, errors)

    private val CounterNewGameViewModel.state get() = uiState.value

    @Test
    fun `without any counter, one must be created first and is then chosen`() = runTest {
        val empty = FakeCounterRepository()
        val viewModel = viewModel(empty)
        assertFalse(viewModel.state.loading)
        assertNull(viewModel.state.counter)
        assertEquals(MissingChoice.COUNTER, viewModel.state.missing)
        empty.createCounter(belote)
        assertEquals("Belote", viewModel.state.counter?.name)
        assertEquals(MissingChoice.PLAYERS, viewModel.state.missing)
    }

    @Test
    fun `the last used counter comes with its last players and its own end`() {
        val state = viewModel().state
        assertEquals(belote, state.counter)
        assertEquals(SettingsSource.LAST_GAME, state.source)
        assertEquals(ids.take(3), state.form.players)
        // Celle du compteur, pas celle de la dernière partie.
        assertEquals(CounterEnd.Target(1000), state.end)
        assertTrue(state.canStart)
    }

    @Test
    fun `each counter keeps its own table and end`() {
        val viewModel = viewModel()
        viewModel.setEnd(CounterEnd.Target(700))
        viewModel.selectCounter(golf.id)
        assertNull(viewModel.state.source)
        assertEquals(golf.end, viewModel.state.end)
        assertTrue(viewModel.state.seats.isEmpty())
        viewModel.seat(ids[4])
        viewModel.selectCounter(belote.id)
        assertEquals(CounterEnd.Target(700), viewModel.state.end)
        assertEquals(3, viewModel.state.seats.size)
        viewModel.selectSource(SettingsSource.BLANK)
        assertEquals(CounterEnd.Target(1000), viewModel.state.end)
        assertTrue(viewModel.state.seats.isEmpty())
    }

    @Test
    fun `playing a game again keeps its counter, its players and its latest end`() {
        val again = mapOf(NewGameStart.GAME to PlayableGame.COUNTER.name, NewGameStart.GAME_ID to 5L)
        val viewModel = viewModel(
            FakeCounterRepository(listOf(CounterUse(golf, 0), CounterUse(belote, 2)), listOf(last, older)),
            again,
        )
        assertEquals(belote, viewModel.state.counter)
        assertEquals(SettingsSource.SAME_GAME, viewModel.state.source)
        assertEquals(CounterEnd.Target(400), viewModel.state.end)
        viewModel.selectCounter(golf.id)
        assertNull(viewModel.state.source)

        val oldest = viewModel(arguments = again + (NewGameStart.GAME_ID to 4L)).state
        assertEquals(CounterEnd.Manual, oldest.end)
        assertEquals(ids.take(2), oldest.form.players)
    }

    @Test
    fun `a game of another kind to play again changes nothing here`() {
        val other = mapOf(NewGameStart.GAME to PlayableGame.SKYJO.name, NewGameStart.GAME_ID to 4L)
        val state = viewModel(arguments = other).state
        assertEquals(SettingsSource.LAST_GAME, state.source)
        assertEquals(ids.take(3), state.form.players)
    }

    @Test
    fun `the next game of a series takes its counter, and only its own series are offered`() {
        series.series.value = listOf(
            Series(1, PlayedGame(GameType.COUNTER, golf.id), "Vacances", setOf(9)),
            Series(2, PlayedGame(GameType.COUNTER, belote.id), "Réveillon", setOf(4)),
        )
        val viewModel = viewModel(arguments = mapOf(NewGameSeries.SERIES_ID to 2L))
        assertEquals(belote, viewModel.state.counter)
        assertEquals(ids.take(2), viewModel.state.form.players)
        assertEquals(listOf("Réveillon" to true), viewModel.state.series.map { it.name to it.checked })
        val ofGolf = viewModel(arguments = mapOf(NewGameSeries.SERIES_ID to 1L))
        assertEquals(golf, ofGolf.state.counter)
        assertEquals(listOf("Vacances" to true), ofGolf.state.series.map { it.name to it.checked })
    }

    @Test
    fun `the end follows the counter until it is chosen for this game`() = runTest {
        val viewModel = viewModel()
        counters.updateCounter(belote.copy(end = CounterEnd.Target(2000)))
        assertEquals(CounterEnd.Target(2000), viewModel.state.end)
        viewModel.setEnd(CounterEnd.Manual)
        counters.updateCounter(belote.copy(end = CounterEnd.Target(3000)))
        assertEquals(CounterEnd.Manual, viewModel.state.end)
    }

    @Test
    fun `a deleted counter gives way to the last used one`() = runTest {
        val viewModel = viewModel()
        viewModel.selectCounter(golf.id)
        counters.deleteCounter(golf.id)
        assertEquals(belote, viewModel.state.counter)
        assertEquals(listOf(belote), viewModel.state.counters)
    }

    @Test
    fun `starting creates the game once, with its end and its series`() {
        val viewModel = viewModel()
        viewModel.moveSeat(ids[2], ids[0])
        viewModel.shiftSeat(ids[2], 1)
        viewModel.unseat(ids[1])
        viewModel.setEnd(CounterEnd.RoundCount(7))
        viewModel.createSeries("Noël")
        viewModel.start()
        viewModel.start()
        assertEquals(3, counters.games.value.size)
        val created = counters.games.value.last()
        assertEquals(created.id, viewModel.state.createdGameId)
        assertEquals(belote, created.counter)
        assertEquals(listOf(ids[0], ids[2]), created.players)
        assertEquals(CounterEnd.RoundCount(7), created.end)
        val saved = series.series.value.single()
        assertEquals(PlayedGame(GameType.COUNTER, belote.id) to setOf(created.id), saved.game to saved.gameIds)
    }

    @Test
    fun `two players at least, eight at most`() {
        val viewModel = viewModel()
        viewModel.unseat(ids[0])
        assertTrue(viewModel.state.canStart)
        viewModel.unseat(ids[1])
        assertEquals(MissingChoice.PLAYERS, viewModel.state.missing)
        viewModel.start()
        assertEquals(2, counters.games.value.size)
    }

    @Test
    fun `a game that cannot be created is reported and can be retried`() = runTest {
        val viewModel = viewModel()
        counters.failing = true
        viewModel.start()
        errors.assertReported()
        assertNull(viewModel.state.createdGameId)
        assertTrue(viewModel.state.canStart)
        counters.failing = false
        viewModel.start()
        assertNotNull(viewModel.state.createdGameId)
    }

    @Test
    fun `a series that cannot be saved does not create the game twice`() = runTest {
        val viewModel = viewModel()
        viewModel.createSeries("Vacances")
        series.failing = true
        viewModel.start()
        errors.assertReported()
        assertNotNull(viewModel.state.createdGameId)
        assertEquals(3, counters.games.value.size)
    }

    @Test
    fun `a new player is seated, a refused name keeps the dialog open`() {
        val viewModel = viewModel()
        viewModel.selectCounter(golf.id)
        viewModel.showNewPlayerDialog(true)
        viewModel.addNewPlayer("Paul", "fox")
        assertEquals(NameError.Taken("Paul"), viewModel.state.nameError)
        viewModel.addNewPlayer("Hugo", "penguin")
        assertEquals("Hugo", viewModel.state.seats.single().player.name)
        assertFalse(viewModel.state.newPlayerDialog)
    }
}
