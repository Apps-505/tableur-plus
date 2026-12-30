package com.leclaude.tableurplus.feature.skullking.newgame

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.feature.newgame.MissingChoice
import com.leclaude.tableurplus.feature.newgame.NewGameStart
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSeriesRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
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

class SkullKingNewGameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()

    private val ids = SampleGames.ids
    private val players = FakePlayerRepository(SampleGames.players)
    private val noGame = FakeSkullKingRepository()
    private val last = SkullKingSampleGames.game(variants = SkullKingSampleGames.allVariants)
    private val oneGame = FakeSkullKingRepository(listOf(last))

    private val series = FakeSeriesRepository(game = PlayedGame(GameType.SKULL_KING))

    private fun viewModel(games: FakeSkullKingRepository = noGame) =
        SkullKingNewGameViewModel(SavedStateHandle(), players, games, series, errors)

    private val kraken = SkullKingVariants(kraken = true)

    private val SkullKingNewGameViewModel.state get() = uiState.value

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
        assertEquals(2, oneGame.games.value.size)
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
        assertEquals(2, oneGame.games.value.size)
    }

    @Test
    fun `without a previous game everything is blank and there is no selector`() {
        val state = viewModel().state
        assertNull(state.source)
        assertEquals(SkullKingNewGameForm.BLANK, state.form)
        assertEquals(SampleGames.players, state.available)
        assertEquals(MissingChoice.PLAYERS, state.missing)
        assertFalse(state.canStart)
    }

    @Test
    fun `the last game is proposed first, only the dealer is missing`() {
        val viewModel = viewModel(oneGame)
        assertEquals(SettingsSource.LAST_GAME, viewModel.state.source)
        assertEquals(ids.take(3), viewModel.state.form.players)
        assertEquals(SkullKingSampleGames.allVariants, viewModel.state.form.variants)
        assertNull(viewModel.state.dealer)
        assertEquals(MissingChoice.DEALER, viewModel.state.missing)
        assertFalse(viewModel.state.canStart)
        viewModel.setFirstDealer(ids[1])
        assertNull(viewModel.state.missing)
        assertTrue(viewModel.state.canStart)
    }

    @Test
    fun `after a finished game, its settings are proposed even if it is not the last one`() {
        val games = FakeSkullKingRepository(
            listOf(
                last.copy(id = 1, lastActivityAt = 1),
                SkullKingSampleGames.game(playerCount = 5).copy(id = 2, lastActivityAt = 2),
            ),
        )

        fun state(game: PlayableGame) = SkullKingNewGameViewModel(
            SavedStateHandle(mapOf(NewGameStart.GAME to game.name, NewGameStart.GAME_ID to 1L)),
            players,
            games,
            series,
            errors,
        ).state
        assertEquals(SettingsSource.SAME_GAME, state(PlayableGame.SKULL_KING).source)
        assertEquals(ids.take(3), state(PlayableGame.SKULL_KING).form.players)
        assertEquals(SkullKingSampleGames.allVariants, state(PlayableGame.SKULL_KING).form.variants)
        // Venu du Skyjo : la dernière partie de Skull King, comme d'habitude.
        assertEquals(SettingsSource.LAST_GAME, state(PlayableGame.SKYJO).source)
        assertEquals(ids, state(PlayableGame.SKYJO).form.players)
    }

    @Test
    fun `each starting point keeps its own changes`() {
        val viewModel = viewModel(oneGame)
        viewModel.setVariants(kraken)
        viewModel.selectSource(SettingsSource.BLANK)
        assertEquals(SkullKingNewGameForm.BLANK, viewModel.state.form)
        viewModel.seat(ids[0])
        viewModel.selectSource(SettingsSource.LAST_GAME)
        assertEquals(kraken, viewModel.state.form.variants)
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
        viewModel.seat(ids[0])
        viewModel.setFirstDealer(ids[0])
        assertEquals(MissingChoice.PLAYERS, viewModel.state.missing)
        viewModel.start()
        assertTrue(noGame.games.value.isEmpty())
        ids.drop(1).take(2).forEach(viewModel::seat)
        viewModel.setFirstDealer(ids[1])
        assertEquals(ids[2], viewModel.state.starter?.id)
        viewModel.setVariants(kraken)
        viewModel.start()
        viewModel.start()
        assertEquals(SkullKingGameSetup(ids.take(3), ids[1], kraken), noGame.games.value.single().setup)
        assertEquals(1L, viewModel.state.createdGameId)
    }

    /** Le Butin n'existe pas à 2 joueurs : il reste choisi, et revient avec un troisième. */
    @Test
    fun `Loot is left out for two players, then comes back`() {
        val viewModel = viewModel(oneGame)
        viewModel.unseat(ids[2])
        viewModel.setFirstDealer(ids[0])
        val withoutLoot = SkullKingSampleGames.allVariants.copy(loot = false)
        assertEquals(withoutLoot, viewModel.state.form.setup?.variants)
        viewModel.seat(ids[2])
        assertEquals(SkullKingSampleGames.allVariants, viewModel.state.form.setup?.variants)
        viewModel.unseat(ids[2])
        viewModel.start()
        assertEquals(withoutLoot, oneGame.games.value.last().setup.variants)
    }

    @Test
    fun `from two to eight players can play`() {
        listOf(1 to false, 2 to true, 8 to true, 9 to false).forEach { (count, enough) ->
            val form = SkullKingNewGameForm.BLANK.copy(
                players = (1L..count).map(::PlayerId),
                firstDealer = PlayerId(1),
            )
            assertEquals(enough, form.setup != null, "$count joueurs")
        }
    }

    @Test
    fun `one panel is open at a time`() {
        val viewModel = viewModel()
        viewModel.openPanel(SkullKingNewGamePanel.VARIANTS)
        assertEquals(SkullKingNewGamePanel.VARIANTS, viewModel.state.panel)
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
