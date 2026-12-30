package com.leclaude.tableurplus.feature.counter.game

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.CounterGames.round
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakeGameRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.assertReported
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.OptIn
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CounterGameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()

    private val running = CounterGames.game(round(4, 30, 20))
    private val over = CounterGames.game(round(4, 1010, 20))
        .copy(finish = CounterFinishState(at = 2, manual = false))

    private fun repository(game: CounterSavedGame) = FakeCounterRepository(initialGames = listOf(game))

    private val games = FakeGameRepository()

    private fun TestScope.viewModel(repository: FakeCounterRepository): CounterGameViewModel {
        val handle = SavedStateHandle(mapOf(CounterGameViewModel.GAME_ID to 1L))
        val viewModel =
            CounterGameViewModel(handle, FakePlayerRepository(SampleGames.players), games, repository, errors)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `a failed action is reported and changes nothing`() = runTest {
        val repository = repository(running)
        val viewModel = viewModel(repository)
        repository.failing = true
        games.failing = true
        val actions = listOf(
            viewModel::finishGame,
            viewModel::duplicate,
            viewModel::deleteGame,
        )
        actions.forEach {
            it()
            errors.assertReported()
        }
        assertEquals(running, repository.games.value.single())
        assertNull(viewModel.openCopy.value)
        assertFalse(viewModel.uiState.value.closed)
    }

    @Test
    fun `a game stopped by hand goes on with the same end`() = runTest {
        val repository = repository(running)
        val viewModel = viewModel(repository)
        viewModel.finishGame()
        assertTrue(repository.games.value.single().isFinished)
        viewModel.resume()
        assertNull(viewModel.uiState.value.endRequest)
        assertFalse(repository.games.value.single().isFinished)
    }

    @Test
    fun `resuming a game whose target is reached asks for a new end`() = runTest {
        val repository = repository(over)
        val viewModel = viewModel(repository)
        viewModel.resume()
        assertEquals(CounterEndAction.RESUME, viewModel.uiState.value.endRequest?.action)
        viewModel.dismissEnd()
        assertTrue(repository.games.value.single().isFinished)

        viewModel.resume()
        viewModel.confirmEnd(CounterEnd.Target(1100))
        assertNull(viewModel.uiState.value.endRequest)
        val resumed = repository.games.value.single()
        assertFalse(resumed.isFinished)
        assertEquals(CounterEnd.Target(1100), resumed.progress.setup.end)
    }

    @Test
    fun `duplicating keeps the original and opens the copy`() = runTest {
        val repository = repository(over)
        val viewModel = viewModel(repository)
        viewModel.duplicate()
        viewModel.confirmEnd(CounterEnd.Manual)
        val copyId = assertNotNull(viewModel.openCopy.value)
        val (original, copy) = repository.games.value
        assertTrue(original.isFinished)
        assertEquals(copyId, copy.id)
        assertFalse(copy.isFinished)
        viewModel.onNavigated()
        assertNull(viewModel.openCopy.value)
    }

    @Test
    fun `deleting the game closes its screen`() = runTest {
        val repository = repository(running)
        val viewModel = viewModel(repository)
        assertFalse(viewModel.uiState.value.closed)
        viewModel.deleteGame()
        assertEquals(listOf(1L), games.deleted)
        repository.games.value = emptyList()
        assertTrue(viewModel.uiState.value.closed)
    }
}
