package com.leclaude.tableurplus.feature.stats

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.GameMode
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.leclaude.tableurplus.domain.papayoo.rules.FinishState as PapayooFinish
import com.leclaude.tableurplus.domain.skyjo.rules.FinishState as SkyjoFinish

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerStatsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val rounds = listOf(SampleGames.round(10, 10, 10, 210, 10))
    private val players = FakePlayerRepository(SampleGames.players)

    /** Papayoo : Camille gagne à la date 1, puis partie en cours. Skyjo : elle finit deuxième à la date 2. */
    private val papayoo = FakePapayooRepository(
        initialGames = listOf(
            SampleGames.game(rounds, id = 1).copy(lastActivityAt = 1, finish = PapayooFinish(1, manual = true)),
            SampleGames.game(rounds, id = 2).copy(lastActivityAt = 3),
        ),
    )
    private val skyjo = FakeSkyjoRepository(
        listOf(
            SkyjoGames.game(GameMode.CLASSIC.settings, SkyjoGames.round(20, 5, 30, 40, closer = 1))
                .copy(lastActivityAt = 2, finish = SkyjoFinish(2, manual = true)),
        ),
    )

    private fun TestScope.viewModel(player: PlayerId): PlayerStatsViewModel {
        val handle = SavedStateHandle(mapOf(PlayerStatsViewModel.PLAYER_ID to player.value))
        val viewModel = PlayerStatsViewModel(handle, players, papayoo, skyjo) { NOW }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `all games together give the wins and the places in order`() = runTest {
        val state = viewModel(SampleGames.ids[0]).uiState.value
        assertEquals("Camille", state.player?.name)
        assertEquals(3, state.roundsPlayed)
        assertEquals(listOf(PlaceUi(1, PlayableGame.PAPAYOO), PlaceUi(2, PlayableGame.SKYJO)), state.summary.places)
        assertEquals(1, state.summary.wins)
        assertEquals(1.5, state.summary.average)
        assertEquals(PlayableGame.entries, state.games.map { it.game })
    }

    @Test
    fun `one game keeps only its own places, the total of rounds stays`() = runTest {
        val viewModel = viewModel(SampleGames.ids[0])
        viewModel.select(PlayableGame.SKYJO)
        val state = viewModel.uiState.value
        assertEquals(listOf(2), state.summary.places.map { it.place })
        assertEquals(listOf(PlayableGame.SKYJO), state.games.map { it.game })
        assertEquals(3, state.roundsPlayed)
        viewModel.select(null)
        assertEquals(2, viewModel.uiState.value.games.size)
    }

    @Test
    fun `a game never played has no card`() = runTest {
        // Léa n'a joué qu'au Papayoo.
        val viewModel = viewModel(SampleGames.ids[4])
        assertEquals(listOf(PlayableGame.PAPAYOO), viewModel.uiState.value.games.map { it.game })
        viewModel.select(PlayableGame.SKYJO)
        assertTrue(viewModel.uiState.value.games.isEmpty())
        assertNull(viewModel.uiState.value.summary.average)
    }

    @Test
    fun `only the five last places are recent`() {
        val places = PlacesUi((1..7).map { PlaceUi(it, PlayableGame.SKYJO) })
        assertEquals(listOf(3, 4, 5, 6, 7), places.recent.map { it.place })
    }

    @Test
    fun `a deleted player leaves an empty screen`() = runTest {
        val viewModel = viewModel(SampleGames.ids[0])
        players.players.value = emptyList()
        assertFalse(viewModel.uiState.value.loading)
        assertNull(viewModel.uiState.value.player)
    }

    private companion object {
        const val NOW = 10L
    }
}
