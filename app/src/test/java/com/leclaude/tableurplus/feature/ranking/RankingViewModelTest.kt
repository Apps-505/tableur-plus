package com.leclaude.tableurplus.feature.ranking

import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.stats.RankingSort
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.ui.format.Dates
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownCounter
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

@OptIn(ExperimentalCoroutinesApi::class)
class RankingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_766_800_000_000
    private val newYear = Dates.startOfYear(now)

    /** Papayoo : cinq parties, Camille en gagne trois et Paul deux ; la première finit juste avant l'année. */
    private val papayoo = FakePapayooRepository(
        List(5) { index ->
            val round = if (index < 3) {
                SampleGames.round(0, 50, 60, 70, 70, payooOne = 2)
            } else {
                SampleGames.round(100, 0, 50, 50, 50)
            }
            SampleGames.game(listOf(round), id = index + 1L)
                .copy(finish = PapayooFinishState(newYear - 1 + index, manual = true))
        },
    )

    /** Skyjo : Paul gagne les deux parties, Léa n'y joue pas. */
    private val skyjo = FakeSkyjoRepository(
        List(2) {
            SkyjoGames.game(SkyjoGameMode.CLASSIC.settings, SkyjoGames.round(20, 5, 30, 40, closer = 1))
                .copy(id = it + 1L, finish = SkyjoFinishState(now, manual = true))
        },
    )

    private val counters = FakeCounterRepository()

    private fun TestScope.viewModel(): RankingViewModel {
        val games = DefaultAllGamesRepository(papayoo, skyjo, counters, FakeSkullKingRepository())
        val viewModel = RankingViewModel(FakePlayerRepository(SampleGames.players), games) { now }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun RankingUiState.places() = ranked.map { it.player.name to it.place }

    @Test
    fun `the ranking opens on all games, always, by share of wins`() = runTest {
        val state = viewModel().uiState.value
        assertFalse(state.loading)
        assertEquals(RankingChoice(game = null, RankingPeriod.ALWAYS, RankingSort.SHARE), state.choice)
        // Paul : 4 victoires sur 7 ; Camille : 3 sur 7.
        assertEquals(listOf("Paul" to 1, "Camille" to 2), state.places().take(2))
        assertEquals(4, state.ranked.first().record.wins)
        assertEquals(7, state.ranked.first().record.games)
        assertTrue(state.unranked.isEmpty())
    }

    @Test
    fun `one game counts only its own games, players without any are hidden`() = runTest {
        val viewModel = viewModel()
        viewModel.selectGame(PlayableGame.PAPAYOO)
        assertEquals("Camille" to 1, viewModel.uiState.value.places().first())
        viewModel.selectGame(PlayableGame.SKYJO)
        val state = viewModel.uiState.value
        assertTrue(state.ranked.isEmpty())
        // Dans l'ordre donné par le dépôt des joueurs.
        assertEquals(
            listOf("Camille" to 2, "Paul" to 2, "Julie" to 2, "Sam" to 2),
            state.unranked.map { it.player.name to it.games },
        )
    }

    @Test
    fun `each counter has its own ranking and keeps it once renamed`() = runTest {
        fun games(counter: Counter, count: Int, firstId: Long) = List(count) {
            CounterGames.game(CounterGames.round(5, 9), counter = counter, playerCount = 2)
                .copy(id = firstId + it, finish = CounterFinishState(now, manual = true))
        }
        counters.games.value = games(CounterGames.belote, 5, 1) + games(CounterGames.golf, 6, 10)
        val viewModel = viewModel()
        val (belote, golf) = listOf(CounterGames.belote, CounterGames.golf).map(ShownCounter::of)
        assertEquals(
            setOf(PlayableGame.PAPAYOO, PlayableGame.SKYJO, PlayableGame.SKULL_KING, belote, golf),
            viewModel.uiState.value.games.toSet(),
        )
        // Belote : le plus grand gagne ; Golf : le plus petit.
        viewModel.selectGame(belote)
        assertEquals(listOf("Paul" to 1, "Camille" to 2), viewModel.uiState.value.places())
        viewModel.selectGame(golf)
        assertEquals(listOf("Camille" to 1, "Paul" to 2), viewModel.uiState.value.places())
        assertEquals(6, viewModel.uiState.value.ranked.first().record.games)

        counters.games.value = games(CounterGames.golf.copy(name = "Mini-golf"), 6, 10)
        assertEquals("Mini-golf", (viewModel.uiState.value.choice.game as ShownCounter).name)
        counters.games.value = emptyList()
        assertNull(viewModel.uiState.value.choice.game)
    }

    @Test
    fun `this year leaves out a game finished just before it`() = runTest {
        val viewModel = viewModel()
        viewModel.selectGame(PlayableGame.PAPAYOO)
        viewModel.selectPeriod(RankingPeriod.THIS_YEAR)
        assertTrue(viewModel.uiState.value.ranked.isEmpty())
        assertEquals(List(5) { 4 }, viewModel.uiState.value.unranked.map { it.games })
        viewModel.selectPeriod(RankingPeriod.ALWAYS)
        assertEquals(5, viewModel.uiState.value.ranked.size)
    }

    @Test
    fun `the sort is applied and keeps the other choices`() = runTest {
        val viewModel = viewModel()
        // Trois parties de Papayoo de plus, gagnées par Léa.
        papayoo.games.value += List(3) { index ->
            SampleGames.game(listOf(SampleGames.round(50, 60, 70, 70, 0, payooOne = 2)), id = 10L + index)
                .copy(finish = PapayooFinishState(now, manual = true))
        }
        // Paul : 4 sur 10 ; Léa : 3 sur 8 ; Camille : 3 sur 10.
        assertEquals(listOf("Paul", "Léa", "Camille"), viewModel.uiState.value.ranked.take(3).map { it.player.name })
        viewModel.selectPeriod(RankingPeriod.THIS_YEAR)
        viewModel.selectSort(RankingSort.WINS)
        val state = viewModel.uiState.value
        assertEquals(RankingChoice(null, RankingPeriod.THIS_YEAR, RankingSort.WINS), state.choice)
        assertEquals("Paul", state.ranked.first().player.name)
        assertEquals(4, state.ranked.first().record.wins)
    }

    @Test
    fun `tied players share a step, and the skipped one stays empty`() = runTest {
        papayoo.games.value = List(5) { index ->
            SampleGames.game(listOf(SampleGames.round(0, 0, 50, 50, 150, payooOne = 4)), id = index + 1L)
                .copy(finish = PapayooFinishState(now, manual = true))
        }
        skyjo.games.value = emptyList()
        val state = viewModel().uiState.value
        assertEquals(listOf("Camille" to 1, "Paul" to 1, "Julie" to 3, "Sam" to 3, "Léa" to 5), state.places())
        assertEquals(
            listOf(listOf("Camille", "Paul"), emptyList(), listOf("Julie", "Sam")),
            state.podium.map { step -> step.players.map { it.player.name } },
        )
    }

    @Test
    fun `the podium has no more steps than ranked players`() = runTest {
        val state = viewModel().uiState.value
        assertEquals(listOf(1, 2, 3), state.podium.map { it.place })
        assertEquals(listOf(1, 2), state.copy(ranked = state.ranked.take(2)).podium.map { it.place })
        assertTrue(state.copy(ranked = emptyList()).podium.isEmpty())
    }
}
