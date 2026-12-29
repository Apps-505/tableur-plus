package com.leclaude.tableurplus.feature.papayoo.game

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.testing.FakeGameRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.round
import com.leclaude.tableurplus.testing.assertReported
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.Int
import kotlin.OptIn
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PapayooGameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()

    private val records = listOf(round(10, 10, 10, 210, 10))

    private fun repository(target: Int, finish: PapayooFinishState?) = FakePapayooRepository(
        initialGames = listOf(SampleGames.game(records, target = target, id = 1).copy(finish = finish)),
    )

    private val games = FakeGameRepository()

    private fun TestScope.viewModel(repository: FakePapayooRepository): PapayooGameViewModel {
        val handle = SavedStateHandle(mapOf(PapayooGameViewModel.GAME_ID to 1L))
        val viewModel =
            PapayooGameViewModel(handle, FakePlayerRepository(SampleGames.players), games, repository, errors)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `a failed action is reported and changes nothing`() = runTest {
        val repository = repository(target = 350, finish = PapayooFinishState(at = 2, manual = true))
        val before = repository.games.value
        val viewModel = viewModel(repository)
        repository.failing = true
        games.failing = true
        listOf(viewModel::resume, viewModel::finishGame, viewModel::deleteLastRound, viewModel::deleteGame).forEach {
            it()
            errors.assertReported()
        }
        viewModel.duplicate()
        viewModel.confirmTarget(500)
        errors.assertReported()
        assertEquals(before, repository.games.value)
        assertNull(viewModel.openCopy.value)
        assertEquals(false, viewModel.uiState.value.closed)
    }

    @Test
    fun `a game stopped early is resumed at once`() = runTest {
        val repository = repository(target = 350, finish = PapayooFinishState(at = 2, manual = true))
        val viewModel = viewModel(repository)
        viewModel.resume()
        assertNull(viewModel.uiState.value.targetRequest)
        assertNull(repository.games.value.single().finish)
    }

    @Test
    fun `resuming a game whose target is reached asks for a new target`() = runTest {
        val repository = repository(target = 200, finish = PapayooFinishState(at = 2, manual = false))
        val viewModel = viewModel(repository)
        viewModel.resume()
        val request = assertNotNull(viewModel.uiState.value.targetRequest)
        assertEquals(PapayooTargetAction.RESUME, request.action)
        assertEquals(211, request.minimumTarget)
        viewModel.dismissTarget()
        assertNotNull(repository.games.value.single().finish)

        viewModel.resume()
        viewModel.confirmTarget(300)
        assertNull(viewModel.uiState.value.targetRequest)
        assertNull(repository.games.value.single().finish)
        assertEquals(300, repository.games.value.single().target)
        assertNull(viewModel.openCopy.value)
    }

    @Test
    fun `duplicating asks for the target, keeps the original and opens the copy`() = runTest {
        val repository = repository(target = 350, finish = null)
        val viewModel = viewModel(repository)
        viewModel.duplicate()
        assertEquals(PapayooTargetAction.DUPLICATE, viewModel.uiState.value.targetRequest?.action)
        viewModel.confirmTarget(400)
        val copyId = assertNotNull(viewModel.openCopy.value)
        assertEquals(400, repository.games.value.first { it.id == copyId }.target)
        assertEquals(350, repository.games.value.first { it.id == 1L }.target)
        viewModel.onNavigated()
        assertNull(viewModel.openCopy.value)
    }

    @Test
    fun `deleting the game closes its screen`() = runTest {
        val repository = repository(target = 350, finish = null)
        val viewModel = viewModel(repository)
        assertFalse(viewModel.uiState.value.closed)
        viewModel.deleteGame()
        assertEquals(listOf(1L), games.deleted)
        repository.games.value = emptyList()
        assertTrue(viewModel.uiState.value.closed)
    }
}
