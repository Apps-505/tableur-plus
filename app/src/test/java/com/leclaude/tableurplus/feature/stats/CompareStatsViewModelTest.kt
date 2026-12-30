package com.leclaude.tableurplus.feature.stats

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.stats.SkyjoPlayerStats
import com.leclaude.tableurplus.feature.players.PlayerRowUi
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.Long
import kotlin.OptIn
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CompareStatsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val finish = PapayooFinishState(1, manual = true)

    /** Papayoo : Camille gagne puis finit deuxième derrière Paul. Skyjo : quatre joueurs, Paul gagne. */
    private val papayoo = FakePapayooRepository(
        listOf(
            SampleGames.game(listOf(SampleGames.round(0, 20, 30, 190, 10, payooOne = 3)), id = 1).copy(finish = finish),
            SampleGames.game(listOf(SampleGames.round(10, 0, 30, 190, 20, payooOne = 3)), id = 2).copy(finish = finish),
        ),
    )
    private val skyjo = FakeSkyjoRepository(
        listOf(
            SkyjoGames.game(SkyjoGameMode.CLASSIC.settings, SkyjoGames.round(20, 5, 30, 40, closer = 1))
                .copy(finish = SkyjoFinishState(2, manual = true)),
        ),
    )

    private fun TestScope.viewModel(game: PlayableGame, id: Long): CompareStatsViewModel {
        val handle =
            SavedStateHandle(mapOf(CompareStatsViewModel.GAME to game.name, CompareStatsViewModel.GAME_ID to id))
        val viewModel = CompareStatsViewModel(
            handle,
            FakePlayerRepository(SampleGames.players),
            DefaultAllGamesRepository(papayoo, skyjo, FakeCounterRepository(), FakeSkullKingRepository()),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    /** État une fois les calculs terminés. */
    private fun TestScope.state(viewModel: CompareStatsViewModel): CompareStatsUiState {
        runCurrent()
        return viewModel.uiState.value
    }

    private val CompareStatsUiState.names get() = players.map { it.player.name }

    @Test
    fun `players of the game are compared at this game, the best first`() = runTest {
        val state = state(viewModel(PlayableGame.PAPAYOO, 1))
        assertEquals(PlayableGame.PAPAYOO, state.selected)
        assertEquals(5, state.players.size)
        // Une victoire chacun : la meilleure place moyenne départage.
        assertEquals(listOf("Camille", "Paul"), state.names.take(2))
        assertEquals(listOf(0.5, 0.5, 0.0), state.players.take(3).map { it.winShare })
        assertEquals(listOf(PlayableGame.PAPAYOO), state.means.map { it.game })
        assertEquals("Sam", state.means.single().means.last().player.name)
    }

    @Test
    fun `all games together add the places, never the scores`() = runTest {
        val viewModel = viewModel(PlayableGame.PAPAYOO, 1)
        viewModel.select(null)
        val state = state(viewModel)
        assertEquals("Paul", state.names.first())
        assertEquals(3, state.players.first().summary.places.size)
        assertEquals(listOf(PlayableGame.PAPAYOO, PlayableGame.SKYJO), state.means.map { it.game })
        // Léa n'a pas joué au Skyjo.
        assertEquals(4, state.means.last().means.size)
    }

    @Test
    fun `the best mean comes first, whichever score wins`() {
        fun names(order: ScoreOrder) = listOf(1L, 2L, 3L).map { id ->
            val stats = SkyjoPlayerStats.of(PlayerId(id), skyjo.games.value)
            val row = PlayerRowUi(PlayerId(id), "J$id", icon = "", colorIndex = 0, gamesPlayed = 1)
            row to listOf(GameStatsUi.Skyjo(stats.copy(common = stats.common.copy(order = order))))
        }.let { CompareStatsUiMapper.map(it, PlayableGame.SKYJO.key) }.means.single().means.map { it.player.name }
        assertEquals(listOf("J2", "J1", "J3"), names(ScoreOrder.LOWEST_WINS))
        assertEquals(listOf("J3", "J1", "J2"), names(ScoreOrder.HIGHEST_WINS))
    }

    @Test
    fun `only the players of the game are compared`() = runTest {
        val state = state(viewModel(PlayableGame.SKYJO, 1))
        assertEquals(setOf("Camille", "Paul", "Julie", "Sam"), state.names.toSet())
    }

    @Test
    fun `without a finished game, a player comes last`() = runTest {
        papayoo.games.value = papayoo.games.value.map { it.copy(finish = null) }
        val state = state(viewModel(PlayableGame.PAPAYOO, 1))
        assertEquals(5, state.players.size)
        assertNull(state.players.first().summary.average)
        assertEquals(1, state.means.size)
    }

    @Test
    fun `a deleted game closes the screen`() = runTest {
        val viewModel = viewModel(PlayableGame.PAPAYOO, 1)
        assertTrue(state(viewModel).found)
        papayoo.games.value = emptyList()
        assertFalse(state(viewModel).found)
    }
}
