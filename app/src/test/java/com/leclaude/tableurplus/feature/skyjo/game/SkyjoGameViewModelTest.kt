package com.leclaude.tableurplus.feature.skyjo.game

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.testing.FakeGameRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.SkyjoGames.round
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
class SkyjoGameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()

    private val running = SkyjoGames.game(SkyjoGameMode.SKYJOBAR.settings, round(4, 30, 20, 18))
    private val over = SkyjoGames.game(SkyjoGameMode.CLASSIC.settings, round(4, 110, 20, 18))
        .copy(finish = SkyjoFinishState(at = 2, manual = false))

    private fun repository(game: SkyjoSavedGame) = FakeSkyjoRepository(listOf(game))

    private val games = FakeGameRepository()

    private fun TestScope.viewModel(repository: FakeSkyjoRepository): SkyjoGameViewModel {
        val handle = SavedStateHandle(mapOf(SkyjoGameViewModel.GAME_ID to 1L))
        val viewModel = SkyjoGameViewModel(handle, FakePlayerRepository(SampleGames.players), games, repository, errors)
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
            viewModel::deleteLastRound,
            viewModel::duplicate,
            viewModel::deleteGame,
            { viewModel.setKitUsed(ids[1], true) },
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
    fun `kits, early finish and deletion reach the repository`() = runTest {
        val repository = repository(running)
        val viewModel = viewModel(repository)
        viewModel.setKitUsed(ids[1], true)
        assertEquals(setOf(ids[1]), repository.games.value.single().usedKits)
        viewModel.finishGame()
        assertTrue(repository.games.value.single().isFinished)
        viewModel.resume()
        assertNull(viewModel.uiState.value.endRequest)
        assertFalse(repository.games.value.single().isFinished)
        viewModel.deleteLastRound()
        assertTrue(repository.games.value.single().records.isEmpty())
    }

    @Test
    fun `resuming a game whose limit is reached asks for a new end`() = runTest {
        val repository = repository(over)
        val viewModel = viewModel(repository)
        viewModel.resume()
        assertEquals(SkyjoEndAction.RESUME, viewModel.uiState.value.endRequest?.action)
        viewModel.dismissEnd()
        assertTrue(repository.games.value.single().isFinished)

        viewModel.resume()
        viewModel.confirmEnd(SkyjoGameEnd.PointLimit(200))
        assertNull(viewModel.uiState.value.endRequest)
        val resumed = repository.games.value.single()
        assertFalse(resumed.isFinished)
        assertEquals(200, resumed.progress.setup.settings.pointLimit)
    }

    @Test
    fun `duplicating keeps the original and opens the copy`() = runTest {
        val repository = repository(over)
        val viewModel = viewModel(repository)
        viewModel.duplicate()
        viewModel.confirmEnd(SkyjoGameEnd.PointLimit(150))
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
