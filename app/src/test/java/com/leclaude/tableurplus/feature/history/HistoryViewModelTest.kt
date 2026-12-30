package com.leclaude.tableurplus.feature.history

import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetAction
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSeriesRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.assertReported
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownCounter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()

    private val papayoo = FakePapayooRepository(
        initialGames = listOf(SampleGames.game(listOf(SampleGames.round(10, 10, 10, 210, 10)))),
    )
    private val running = SkyjoGames.skyjobar()
    private val over = SkyjoGames.game(SkyjoGameMode.CLASSIC.settings, SkyjoGames.round(4, 110, 20, 18))
        .copy(finish = SkyjoFinishState(at = 2, manual = false))

    private val belote = CounterGames.game(CounterGames.round(300, 200, 100))
    private val beloteOver = CounterGames.game(CounterGames.round(1010, 200, 100))
        .copy(finish = CounterFinishState(at = 2, manual = false))
    private val yams = CounterGames.game(counter = CounterGames.belote.copy(id = 2, name = "Yams")).copy(id = 2)

    private val tied = SkullKingSampleGames.game(SkullKingSampleGames.tenRounds)
        .copy(finish = SkullKingFinishState(at = 2, manual = false))

    private val series = FakeSeriesRepository()

    private fun TestScope.viewModel(
        skyjo: FakeSkyjoRepository = FakeSkyjoRepository(listOf(running)),
        counters: FakeCounterRepository = FakeCounterRepository(),
        skullKing: FakeSkullKingRepository = FakeSkullKingRepository(),
    ): HistoryViewModel {
        val viewModel = HistoryViewModel(
            DefaultAllGamesRepository(papayoo, skyjo, counters, skullKing),
            papayoo,
            skyjo,
            counters,
            skullKing,
            FakePlayerRepository(SampleGames.players),
            series,
            errors,
        ) { NOW }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun shown(viewModel: HistoryViewModel) =
        viewModel.uiState.value.months.flatMap { month -> month.entries.flatMap { it.games }.map { it.item.game } }

    @Test
    fun `a game icon keeps only its games, then shows all again`() = runTest {
        val viewModel = viewModel()
        assertEquals(setOf(PlayableGame.PAPAYOO, PlayableGame.SKYJO), shown(viewModel).toSet())
        viewModel.toggleGame(PlayableGame.SKYJO)
        assertEquals(listOf(PlayableGame.SKYJO), shown(viewModel))
        viewModel.toggleGame(PlayableGame.PAPAYOO)
        assertEquals(listOf(PlayableGame.PAPAYOO), shown(viewModel))
        viewModel.toggleGame(PlayableGame.PAPAYOO)
        assertEquals(2, shown(viewModel).size)
    }

    @Test
    fun `a failed copy or series choice is reported`() = runTest {
        val skyjo = FakeSkyjoRepository(listOf(running))
        val viewModel = viewModel(skyjo)
        skyjo.failing = true
        viewModel.duplicate(PlayableGame.SKYJO, running.id)
        errors.assertReported()
        assertNull(viewModel.openCopy.value)
        series.failing = true
        viewModel.editSeries(PlayableGame.SKYJO, running.id)
        viewModel.createSeries("Vacances")
        viewModel.closeSeries()
        errors.assertReported()
        assertTrue(series.series.value.isEmpty())
    }

    @Test
    fun `a filter without result is not an empty history`() = runTest {
        val viewModel = viewModel()
        viewModel.setStatus(HistoryStatus.FINISHED)
        viewModel.setQuery("Paul")
        assertTrue(viewModel.uiState.value.hasGames)
        assertTrue(shown(viewModel).isEmpty())
    }

    @Test
    fun `copying a Papayoo game asks for its target, then opens the copy`() = runTest {
        val viewModel = viewModel()
        viewModel.duplicate(PlayableGame.PAPAYOO, 1)
        assertEquals(PapayooTargetAction.DUPLICATE, viewModel.uiState.value.targetRequest?.action)
        viewModel.dismissCopy()
        assertNull(viewModel.uiState.value.targetRequest)
        viewModel.duplicate(PlayableGame.PAPAYOO, 1)
        viewModel.confirmTarget(400)
        assertNull(viewModel.uiState.value.targetRequest)
        val (game, copyId) = assertNotNull(viewModel.openCopy.value)
        assertEquals(PlayableGame.PAPAYOO, game)
        assertEquals(400, papayoo.games.value.first { it.id == copyId }.target)
        viewModel.onNavigated()
        assertNull(viewModel.openCopy.value)
    }

    @Test
    fun `a Skyjo game is copied at once, unless its end is reached`() = runTest {
        val first = viewModel()
        first.duplicate(PlayableGame.SKYJO, 1)
        assertNull(first.uiState.value.endRequest)
        assertEquals(PlayableGame.SKYJO to 2L, first.openCopy.value)

        val second = viewModel(FakeSkyjoRepository(listOf(over)))
        second.duplicate(PlayableGame.SKYJO, 1)
        assertNotNull(second.uiState.value.endRequest)
        assertNull(second.openCopy.value)
        second.confirmEnd(SkyjoGameEnd.PointLimit(200))
        assertNull(second.uiState.value.endRequest)
        assertEquals(PlayableGame.SKYJO to 2L, second.openCopy.value)
    }

    /**
     * Sans cette question, copier la partie échouerait : elle serait déjà finie. Au Skull King, rien à demander : une
     * manche s'ajoute. Sans `else`, pour chaque jeu.
     */
    @Test
    fun `a game of any kind that reached its end can be copied, once a new one is chosen`() = runTest {
        PlayableGame.entries.forEach { game ->
            val viewModel = when (game) {
                PlayableGame.PAPAYOO -> viewModel()
                PlayableGame.SKYJO -> viewModel(FakeSkyjoRepository(listOf(over)))
                PlayableGame.COUNTER -> viewModel(counters = FakeCounterRepository(initialGames = listOf(beloteOver)))
                PlayableGame.SKULL_KING -> viewModel(skullKing = FakeSkullKingRepository(listOf(tied)))
            }
            viewModel.duplicate(game, 1)
            val state = viewModel.uiState.value
            val asked = listOfNotNull(state.targetRequest, state.endRequest, state.counterEndRequest).size
            assertEquals(if (game == PlayableGame.SKULL_KING) 0 else 1, asked, "$game")
            assertEquals((game to 2L).takeIf { asked == 0 }, viewModel.openCopy.value, "$game")
        }
    }

    @Test
    fun `one icon keeps the games of every counter, and the search finds one by its name`() = runTest {
        val viewModel = viewModel(counters = FakeCounterRepository(initialGames = listOf(belote, yams)))
        viewModel.toggleGame(PlayableGame.COUNTER)
        assertEquals(setOf("Belote", "Yams"), shown(viewModel).map { (it as ShownCounter).name }.toSet())
        viewModel.toggleGame(PlayableGame.COUNTER)
        viewModel.setQuery("yÂm")
        assertEquals(listOf("Yams"), shown(viewModel).map { (it as ShownCounter).name })
        viewModel.setQuery("belote paul")
        assertEquals(listOf("Belote"), shown(viewModel).map { (it as ShownCounter).name })
    }

    @Test
    fun `a counter game is copied at once, unless its end is reached`() = runTest {
        val first = viewModel(counters = FakeCounterRepository(initialGames = listOf(belote)))
        first.duplicate(PlayableGame.COUNTER, 1)
        assertNull(first.uiState.value.counterEndRequest)
        assertEquals(PlayableGame.COUNTER to 2L, first.openCopy.value)

        val counters = FakeCounterRepository(initialGames = listOf(beloteOver))
        val second = viewModel(counters = counters)
        second.duplicate(PlayableGame.COUNTER, 1)
        assertNull(second.openCopy.value)
        second.confirmCounterEnd(CounterEnd.Target(1500))
        assertNull(second.uiState.value.counterEndRequest)
        assertEquals(PlayableGame.COUNTER to 2L, second.openCopy.value)
        assertEquals(CounterEnd.Target(1500), counters.games.value.last().progress.setup.end)
    }

    @Test
    fun `a Skull King game has its own icon, and its copy can go on`() = runTest {
        val skullKing = FakeSkullKingRepository(listOf(tied))
        val viewModel = viewModel(skullKing = skullKing)
        viewModel.toggleGame(PlayableGame.SKULL_KING)
        assertEquals(listOf(PlayableGame.SKULL_KING), shown(viewModel))
        viewModel.duplicate(PlayableGame.SKULL_KING, 1)
        val copy = skullKing.games.value.last()
        assertEquals(1L, copy.sourceGameId)
        assertEquals(11, copy.roundCount)
        viewModel.onNavigated()
        skullKing.failing = true
        viewModel.duplicate(PlayableGame.SKULL_KING, 1)
        errors.assertReported()
        assertNull(viewModel.openCopy.value)
    }

    @Test
    fun `the series of a game are saved when their choice is closed`() = runTest {
        val viewModel = viewModel()
        viewModel.editSeries(PlayableGame.SKYJO, 1)
        viewModel.createSeries("Réveillon")
        viewModel.createSeries("Vacances")
        assertTrue(series.series.value.isEmpty())
        viewModel.closeSeries()
        assertNull(viewModel.uiState.value.seriesPicker)
        assertEquals(listOf("Réveillon", "Vacances"), series.series.value.map { it.name })

        viewModel.editSeries(PlayableGame.SKYJO, 1)
        val options = assertNotNull(viewModel.uiState.value.seriesPicker).options
        assertTrue(options.all { it.checked })
        viewModel.toggleSeries(options.first { it.name == "Réveillon" })
        viewModel.closeSeries()
        assertEquals(listOf("Vacances"), series.series.value.map { it.name })
    }

    private companion object {
        const val NOW = 1_766_300_000_000
    }
}
