package com.leclaude.tableurplus.feature.skyjo.newgame

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.feature.newgame.MissingChoice
import com.leclaude.tableurplus.feature.newgame.NewGameSeries
import com.leclaude.tableurplus.feature.newgame.NewGameStart
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoEndChoices
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSeriesRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.assertReported
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.Long
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkyjoNewGameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()

    private val players = FakePlayerRepository(SampleGames.players)
    private val noGame = FakeSkyjoRepository()
    private val oneGame = FakeSkyjoRepository(listOf(SkyjoGames.game(SkyjoGameMode.SURVIVAL.settings)))

    private val series = FakeSeriesRepository()

    private fun viewModel(games: FakeSkyjoRepository = noGame, nextOf: Long = NewGameSeries.NO_SERIES) =
        SkyjoNewGameViewModel(
            SavedStateHandle(mapOf(NewGameSeries.SERIES_ID to nextOf)),
            players,
            games,
            series,
            errors,
        )

    private val SkyjoNewGameViewModel.state get() = uiState.value

    @Test
    fun `a game that cannot be created is reported and can be retried`() = runTest {
        val viewModel = viewModel(oneGame)
        oneGame.failing = true
        viewModel.start()
        errors.assertReported()
        assertNull(viewModel.state.createdGameId)
        assertTrue(viewModel.state.canStart)
        oneGame.failing = false
        viewModel.start()
        assertNotNull(viewModel.state.createdGameId)
        assertEquals(1, oneGame.created.size)
    }

    @Test
    fun `a series that cannot be saved does not create the game twice`() = runTest {
        val viewModel = viewModel(oneGame)
        viewModel.createSeries("Vacances")
        series.failing = true
        viewModel.start()
        errors.assertReported()
        assertNotNull(viewModel.state.createdGameId)
        assertEquals(1, oneGame.created.size)
    }

    @Test
    fun `without a previous game the settings are blank, in Classic mode`() {
        val state = viewModel().state
        assertNull(state.source)
        assertEquals(SkyjoGameMode.CLASSIC.settings, state.form.settings)
        assertEquals(MissingChoice.PLAYERS, state.missing)
        assertFalse(state.canStart)
    }

    @Test
    fun `after a finished game, its settings are proposed even if it is not the last one`() {
        val games = FakeSkyjoRepository(
            listOf(
                SkyjoGames.game(SkyjoGameMode.CLASSIC.settings).copy(id = 1, lastActivityAt = 1),
                SkyjoGames.game(SkyjoGameMode.SURVIVAL.settings).copy(id = 2, lastActivityAt = 2),
            ),
        )
        val arguments = mapOf(NewGameStart.GAME to PlayableGame.SKYJO.name, NewGameStart.GAME_ID to 1L)
        val state = SkyjoNewGameViewModel(SavedStateHandle(arguments), players, games, series, errors).state
        assertEquals(SettingsSource.SAME_GAME, state.source)
        assertEquals(SkyjoGameMode.CLASSIC.settings, state.form.settings)
        assertTrue(state.canStart)
    }

    @Test
    fun `the last game can start again at once`() {
        val viewModel = viewModel(oneGame)
        assertEquals(SettingsSource.LAST_GAME, viewModel.state.source)
        assertEquals(SkyjoGameMode.SURVIVAL.settings, viewModel.state.form.settings)
        assertTrue(viewModel.state.canStart)
        viewModel.selectSource(SettingsSource.BLANK)
        assertEquals(SkyjoNewGameForm.BLANK, viewModel.state.form)
    }

    @Test
    fun `players are seated once, reordered and removed`() {
        val viewModel = viewModel()
        (ids.take(3) + ids[0]).forEach(viewModel::seat)
        viewModel.moveSeat(ids[2], ids[0])
        viewModel.shiftSeat(ids[2], 1)
        assertEquals(listOf(ids[0], ids[2], ids[1]), viewModel.state.form.players)
        viewModel.unseat(ids[2])
        assertEquals(listOf(ids[0], ids[1]), viewModel.state.seats.map { it.player.id })
    }

    @Test
    fun `starting creates the game with the chosen settings, once`() {
        val viewModel = viewModel()
        viewModel.seat(ids[0])
        viewModel.start()
        assertTrue(noGame.created.isEmpty())
        viewModel.seat(ids[1])
        viewModel.setSettings(SkyjoGameMode.SKYJOBAR.settings)
        viewModel.start()
        viewModel.start()
        assertEquals(listOf(SkyjoGameSetup(ids.take(2), SkyjoGameMode.SKYJOBAR.settings)), noGame.created)
        assertEquals(1L, viewModel.state.createdGameId)
    }

    private fun checked(viewModel: SkyjoNewGameViewModel) = viewModel.state.series.filter { it.checked }.map { it.name }

    @Test
    fun `the series of the last game are checked, none with blank settings`() {
        series.series.value = listOf(
            Series(1, PlayedGame(GameType.SKYJO), "Réveillon", setOf(1)),
            Series(2, PlayedGame(GameType.SKYJO), "Vacances", setOf(9)),
            Series(3, PlayedGame(GameType.PAPAYOO), "Autre jeu", setOf(8)),
        )
        val viewModel = viewModel(oneGame)
        assertEquals(listOf("Vacances", "Réveillon"), viewModel.state.series.map { it.name })
        assertEquals(listOf("Réveillon"), checked(viewModel))
        viewModel.toggleSeries(viewModel.state.series.first { it.name == "Vacances" })
        viewModel.createSeries("Noël")
        viewModel.start()
        assertEquals(
            listOf("Réveillon", "Vacances", "Noël"),
            series.series.value.filter { 1L in it.gameIds }.map { it.name },
        )

        viewModel.selectSource(SettingsSource.BLANK)
        assertTrue(checked(viewModel).isEmpty())
    }

    @Test
    fun `the next game of a series starts from its own last game`() {
        val inSeries = SkyjoGames.game(SkyjoGameMode.SURVIVAL.settings).copy(id = 4, lastActivityAt = 10)
        val later = SkyjoGames.game(SkyjoGameMode.CLASSIC.settings).copy(id = 5, lastActivityAt = 20)
        series.series.value = listOf(
            Series(1, PlayedGame(GameType.SKYJO), "Réveillon", setOf(4)),
            Series(2, PlayedGame(GameType.SKYJO), "Vacances", setOf(4, 5)),
        )
        val viewModel = viewModel(FakeSkyjoRepository(listOf(inSeries, later)), nextOf = 1)
        assertEquals(SkyjoGameMode.SURVIVAL.settings, viewModel.state.form.settings)
        assertEquals(listOf("Réveillon"), checked(viewModel))
        viewModel.selectSource(SettingsSource.BLANK)
        assertEquals(listOf("Réveillon"), checked(viewModel))
    }

    @Test
    fun `a new player is seated, a refused name keeps the dialog open`() {
        val viewModel = viewModel()
        viewModel.showNewPlayerDialog(true)
        viewModel.addNewPlayer("Paul", "fox")
        assertEquals(NameError.Taken("Paul"), viewModel.state.nameError)
        viewModel.addNewPlayer("Hugo", "penguin")
        assertEquals("Hugo", viewModel.state.seats.single().player.name)
        assertFalse(viewModel.state.newPlayerDialog)
    }

    @Test
    fun `typed limits and rounds are checked`() {
        assertEquals(120, SkyjoEndChoices.parseLimit(" 120 "))
        listOf("", "105", "0", "10000").forEach { assertNull(SkyjoEndChoices.parseLimit(it)) }
        assertEquals(99, SkyjoEndChoices.parseRounds("99"))
        listOf("0", "100").forEach { assertNull(SkyjoEndChoices.parseRounds(it)) }
    }
}
