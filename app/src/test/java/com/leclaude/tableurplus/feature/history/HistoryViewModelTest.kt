package com.leclaude.tableurplus.feature.history

import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetAction
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSeriesRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.assertReported
import com.leclaude.tableurplus.ui.games.PlayableGame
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

    private val series = FakeSeriesRepository()

    private fun TestScope.viewModel(
        skyjo: FakeSkyjoRepository = FakeSkyjoRepository(listOf(running)),
    ): HistoryViewModel {
        val viewModel = HistoryViewModel(
            DefaultAllGamesRepository(papayoo, skyjo),
            papayoo,
            skyjo,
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
        assertEquals(PlayableGame.entries.toSet(), shown(viewModel).toSet())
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

    /** Sans cette question, copier la partie échouerait : elle serait déjà finie. Sans `else`, pour chaque jeu. */
    @Test
    fun `a game of any kind that reached its end asks for a new one before the copy`() = runTest {
        PlayableGame.entries.forEach { game ->
            val viewModel = when (game) {
                PlayableGame.PAPAYOO -> viewModel()
                PlayableGame.SKYJO -> viewModel(FakeSkyjoRepository(listOf(over)))
            }
            viewModel.duplicate(game, 1)
            val state = viewModel.uiState.value
            assertEquals(1, listOfNotNull(state.targetRequest, state.endRequest).size, "$game")
            assertNull(viewModel.openCopy.value, "$game")
        }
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
