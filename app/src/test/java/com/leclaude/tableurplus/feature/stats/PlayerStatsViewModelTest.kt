package com.leclaude.tableurplus.feature.stats

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownCounter
import com.leclaude.tableurplus.ui.games.ShownGame
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.OptIn
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerStatsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val rounds = listOf(SampleGames.round(10, 10, 10, 210, 10))
    private val players = FakePlayerRepository(SampleGames.players)

    /** Papayoo : Camille gagne à la date 1, puis partie en cours. Skyjo : elle finit deuxième à la date 2. */
    private val papayoo = FakePapayooRepository(
        initialGames = listOf(
            SampleGames.game(rounds, id = 1).copy(lastActivityAt = 1, finish = PapayooFinishState(1, manual = true)),
            SampleGames.game(rounds, id = 2).copy(lastActivityAt = 3),
        ),
    )
    private val skyjo = FakeSkyjoRepository(
        listOf(
            SkyjoGames.game(SkyjoGameMode.CLASSIC.settings, SkyjoGames.round(20, 5, 30, 40, closer = 1))
                .copy(lastActivityAt = 2, finish = SkyjoFinishState(2, manual = true)),
        ),
    )

    private val counters = FakeCounterRepository()
    private val skullKing = FakeSkullKingRepository()

    private fun TestScope.viewModel(player: PlayerId, game: ShownGame? = null): PlayerStatsViewModel {
        val handle = SavedStateHandle(
            mapOf(
                PlayerStatsViewModel.PLAYER_ID to player.value,
                StatsArguments.SELECTED_GAME to StatsArguments.of(game),
            ),
        )
        val games = DefaultAllGamesRepository(papayoo, skyjo, counters, skullKing)
        val viewModel = PlayerStatsViewModel(handle, players, games) { NOW }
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
        assertEquals(listOf(PlayableGame.PAPAYOO, PlayableGame.SKYJO), state.games.map { it.game })
        assertEquals(1, state.achievements.earned)
    }

    @Test
    fun `one game keeps only its own places, the total of rounds stays`() = runTest {
        val viewModel = viewModel(SampleGames.ids[0])
        viewModel.select(PlayableGame.SKYJO)
        val state = viewModel.uiState.value
        assertEquals(listOf(2), state.summary.places.map { it.place })
        assertEquals(listOf(PlayableGame.SKYJO), state.games.map { it.game })
        assertEquals(3, state.roundsPlayed)
        // Les succès sont ceux de tous les jeux, quel que soit le choix : ici Couronnes, au Papayoo.
        assertEquals(1, state.achievements.earned)
        viewModel.select(null)
        assertEquals(2, viewModel.uiState.value.games.size)
    }

    @Test
    fun `the screen can open on one game`() = runTest {
        val state = viewModel(SampleGames.ids[0], PlayableGame.SKYJO).uiState.value
        assertEquals(PlayableGame.SKYJO, state.selected)
        assertEquals(listOf(PlayableGame.SKYJO), state.games.map { it.game })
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

    /** Deux compteurs de sens contraire : mélangés, ni la moyenne ni la meilleure manche n'auraient de sens. */
    @Test
    fun `each counter has its own statistics, offered only to those who played it`() = runTest {
        val finish = CounterFinishState(at = 5, manual = true)
        counters.games.value = listOf(
            CounterGames.game(CounterGames.round(100, 50, -30), CounterGames.round(20, 90, 0))
                .copy(lastActivityAt = 8, finish = finish),
            CounterGames.game(CounterGames.round(3, 9), counter = CounterGames.golf, playerCount = 2)
                .copy(id = 2, lastActivityAt = 9, finish = finish),
        )
        val belote = ShownCounter.of(CounterGames.belote)
        val golf = ShownCounter.of(CounterGames.golf)
        val camille = viewModel(SampleGames.ids[0], belote).uiState.value
        assertEquals(
            listOf(PlayableGame.PAPAYOO, PlayableGame.SKYJO, PlayableGame.SKULL_KING, golf, belote),
            camille.choices,
        )
        assertEquals(belote, camille.selected)
        val stats = camille.games.single().common
        assertEquals(60.0, stats.roundScores?.mean)
        assertEquals(100 to 20, stats.bestRound?.score to stats.worstRound?.score)
        assertEquals(PlacesUi(listOf(PlaceUi(2, belote))), camille.summary)
        // Julie n'a pas joué au Golf.
        val julie = viewModel(SampleGames.ids[2], golf).uiState.value
        assertEquals(listOf(PlayableGame.PAPAYOO, PlayableGame.SKYJO, PlayableGame.SKULL_KING, belote), julie.choices)
        assertNull(julie.selected)
    }

    @Test
    fun `a Skull King game has its own card`() = runTest {
        skullKing.games.value = listOf(
            SkullKingSampleGames.game(SkullKingSampleGames.tenRounds)
                .copy(lastActivityAt = 9, finish = SkullKingFinishState(9, manual = false)),
        )
        val state = viewModel(SampleGames.ids[0], PlayableGame.SKULL_KING).uiState.value
        val card = state.games.single() as GameStatsUi.SkullKing
        // Mises réussies : manches 1, 2, 3, 5, 7 et 9, dont deux mises à zéro. Bonus : 30 + 10 en 10 manches.
        assertEquals(6, card.stats.bidsMade)
        assertEquals(2 to 2, card.stats.zeroBidsMade to card.stats.zeroBids)
        assertEquals(4.0, card.stats.averageBonus)
        assertEquals(listOf(PlaceUi(1, PlayableGame.SKULL_KING)), state.summary.places)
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
