package com.leclaude.tableurplus.feature.papayoo.newgame

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariantChoice
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.feature.newgame.MissingChoice
import com.leclaude.tableurplus.feature.newgame.NewGameStart
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooTarget
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.testing.CreatedGame
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSeriesRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.assertReported
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PapayooNewGameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()

    private val ids = SampleGames.ids
    private val players = FakePlayerRepository(SampleGames.players)
    private val noGame = FakePapayooRepository()
    private val oneGame = FakePapayooRepository(listOf(SampleGames.game(emptyList(), target = 500)))

    private val series = FakeSeriesRepository(game = PlayedGame(GameType.PAPAYOO))

    private fun viewModel(games: FakePapayooRepository = noGame) =
        PapayooNewGameViewModel(SavedStateHandle(), players, games, series, errors)

    private val PapayooNewGameViewModel.state get() = uiState.value

    @Test
    fun `a game that cannot be created is reported and can be retried`() = runTest {
        val viewModel = viewModel(oneGame)
        viewModel.setFirstDealer(ids[1])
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
        viewModel.setFirstDealer(ids[1])
        viewModel.createSeries("Vacances")
        series.failing = true
        viewModel.start()
        errors.assertReported()
        assertNotNull(viewModel.state.createdGameId)
        assertEquals(1, oneGame.created.size)
    }

    @Test
    fun `without a previous game everything is blank and there is no selector`() {
        val state = viewModel().state
        assertNull(state.source)
        assertEquals(PapayooNewGameForm.BLANK, state.form)
        assertEquals(350, state.form.target)
        assertEquals(SampleGames.players, state.available)
        assertEquals(MissingChoice.PLAYERS, state.missing)
        assertFalse(state.canStart)
    }

    @Test
    fun `the last game is proposed first, only the dealer is missing`() {
        val viewModel = viewModel(oneGame)
        assertEquals(SettingsSource.LAST_GAME, viewModel.state.source)
        assertEquals(ids, viewModel.state.form.players)
        assertEquals(500, viewModel.state.form.target)
        assertEquals(SampleGames.variants, viewModel.state.form.variants.effective)
        assertNull(viewModel.state.dealer)
        assertEquals(MissingChoice.DEALER, viewModel.state.missing)
        assertFalse(viewModel.state.canStart)
        viewModel.setFirstDealer(ids[1])
        assertNull(viewModel.state.missing)
        assertTrue(viewModel.state.canStart)
    }

    @Test
    fun `after a finished game, its settings are proposed even if it is not the last one`() {
        val games = FakePapayooRepository(
            listOf(
                SampleGames.game(emptyList(), target = 500, id = 1).copy(lastActivityAt = 1),
                SampleGames.game(emptyList(), target = 300, id = 2).copy(lastActivityAt = 2),
            ),
        )

        fun state(game: PlayableGame) = PapayooNewGameViewModel(
            SavedStateHandle(mapOf(NewGameStart.GAME to game.name, NewGameStart.GAME_ID to 1L)),
            players,
            games,
            series,
            errors,
        ).state
        assertEquals(SettingsSource.SAME_GAME, state(PlayableGame.PAPAYOO).source)
        assertEquals(500, state(PlayableGame.PAPAYOO).form.target)
        // Venu du Skyjo : la dernière partie de Papayoo, comme d'habitude.
        assertEquals(SettingsSource.LAST_GAME, state(PlayableGame.SKYJO).source)
        assertEquals(300, state(PlayableGame.SKYJO).form.target)
    }

    @Test
    fun `each starting point keeps its own changes`() {
        val viewModel = viewModel(oneGame)
        viewModel.setTarget(420)
        viewModel.selectSource(SettingsSource.BLANK)
        assertEquals(PapayooNewGameForm.BLANK, viewModel.state.form)
        viewModel.seat(ids[0])
        viewModel.selectSource(SettingsSource.LAST_GAME)
        assertEquals(420, viewModel.state.form.target)
        viewModel.selectSource(SettingsSource.BLANK)
        assertEquals(listOf(ids[0]), viewModel.state.form.players)
    }

    @Test
    fun `players are seated once, reordered and removed`() {
        val viewModel = viewModel()
        ids.take(3).forEach(viewModel::seat)
        viewModel.seat(ids[0])
        viewModel.moveSeat(ids[2], ids[0])
        assertEquals(listOf(ids[2], ids[0], ids[1]), viewModel.state.form.players)
        viewModel.shiftSeat(ids[2], 1)
        viewModel.shiftSeat(ids[0], -1)
        assertEquals(listOf(ids[0], ids[2], ids[1]), viewModel.state.form.players)
        viewModel.unseat(ids[2])
        assertEquals(listOf(ids[0], ids[1]), viewModel.state.seats.map { it.player.id })
        assertEquals(ids.drop(2), viewModel.state.available.map { it.id })
    }

    @Test
    fun `the first dealer must be seated and is cleared when removed`() {
        val viewModel = viewModel()
        viewModel.setFirstDealer(ids[0])
        assertNull(viewModel.state.dealer)
        viewModel.seat(ids[0])
        viewModel.setFirstDealer(ids[0])
        assertEquals(ids[0], viewModel.state.dealer?.id)
        viewModel.unseat(ids[0])
        assertNull(viewModel.state.form.firstDealer)
    }

    @Test
    fun `a new player is created and seated, a refused name keeps the dialog open`() {
        val viewModel = viewModel()
        viewModel.showNewPlayerDialog(true)
        viewModel.addNewPlayer("Paul", "fox")
        assertEquals(NameError.Taken("Paul"), viewModel.state.nameError)
        viewModel.addNewPlayer(" ", "fox")
        assertEquals(NameError.Blank, viewModel.state.nameError)
        assertTrue(viewModel.state.newPlayerDialog)
        viewModel.addNewPlayer("Hugo", "penguin")
        assertEquals("Hugo", viewModel.state.seats.single().player.name)
        assertFalse(viewModel.state.newPlayerDialog)
    }

    @Test
    fun `starting creates the game with the chosen settings, once`() {
        val viewModel = viewModel()
        ids.take(2).forEach(viewModel::seat)
        viewModel.setFirstDealer(ids[1])
        viewModel.start()
        assertTrue(noGame.created.isEmpty())
        viewModel.seat(ids[2])
        viewModel.setRotation(PapayooDealerRotation.COUNTERCLOCKWISE)
        viewModel.setTarget(500)
        viewModel.setVariantsEnabled(true)
        viewModel.setVariants(PapayooVariants(exactScore = true))
        viewModel.start()
        viewModel.start()
        val setup =
            PapayooGameSetup(
                ids.take(3),
                PapayooVariants(exactScore = true),
                ids[1],
                PapayooDealerRotation.COUNTERCLOCKWISE,
            )
        assertEquals(listOf(CreatedGame(setup, 500)), noGame.created)
        assertEquals(1L, viewModel.state.createdGameId)
    }

    @Test
    fun `variants turned off are kept aside but not used`() {
        val form = PapayooNewGameForm.BLANK.copy(
            players = ids,
            firstDealer = ids[0],
            variants = PapayooVariantChoice(enabled = false, PapayooVariants(grandSlam = true)),
        )
        assertEquals(PapayooVariants.NONE, form.setup?.variants)
    }

    @Test
    fun `only targets from 1 to 9999 are accepted`() {
        val viewModel = viewModel()
        viewModel.setTarget(0)
        viewModel.setTarget(10_000)
        assertEquals(350, viewModel.state.form.target)
        assertEquals(420, PapayooTarget.parse(" 420 "))
        listOf("abc", "", "0", "10000").forEach { assertNull(PapayooTarget.parse(it)) }
    }

    @Test
    fun `one panel is open at a time`() {
        val viewModel = viewModel()
        viewModel.openPanel(PapayooNewGamePanel.TARGET)
        assertEquals(PapayooNewGamePanel.TARGET, viewModel.state.panel)
        viewModel.closePanel()
        assertNull(viewModel.state.panel)
    }

    @Test
    fun `a new series is created with the game`() {
        val viewModel = viewModel()
        SampleGames.ids.take(3).forEach(viewModel::seat)
        viewModel.setFirstDealer(SampleGames.ids[0])
        viewModel.createSeries(" Réveillon ")
        viewModel.createSeries("réveillon")
        assertEquals(listOf("Réveillon"), viewModel.uiState.value.series.map { it.name })
        assertTrue(series.series.value.isEmpty())
        viewModel.start()
        assertEquals("Réveillon", series.series.value.single().name)
    }
}
