package com.leclaude.tableurplus.feature.skullking.game

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.testing.FakeGameRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.testing.assertReported
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SkullKingGameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()
    private val games = FakeGameRepository()
    private val running = SkullKingSampleGames.game(SkullKingSampleGames.fiveRounds)
    private val tied = SkullKingSampleGames.game(SkullKingSampleGames.tenRounds)
        .copy(finish = SkullKingFinishState(at = 2, manual = false))

    private fun TestScope.viewModel(repository: FakeSkullKingRepository): SkullKingGameViewModel {
        val handle = SavedStateHandle(mapOf(SkullKingGameViewModel.GAME_ID to 1L))
        val viewModel =
            SkullKingGameViewModel(handle, FakePlayerRepository(SampleGames.players), games, repository, errors)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun repository(game: SkullKingSavedGame) = FakeSkullKingRepository(listOf(game))

    @Test
    fun `a failed action is reported and changes nothing`() = runTest {
        val repository = repository(running)
        val viewModel = viewModel(repository)
        repository.failing = true
        games.failing = true
        listOf(viewModel::finishGame, viewModel::resume, viewModel::duplicate, viewModel::deleteGame).forEach {
            it()
            errors.assertReported()
        }
        assertEquals(running, repository.games.value.single())
        assertNull(viewModel.openCopy.value)
        assertFalse(viewModel.uiState.value.closed)
    }

    @Test
    fun `a game stopped by hand goes on as planned`() = runTest {
        val repository = repository(running)
        val viewModel = viewModel(repository)
        viewModel.finishGame()
        assertTrue(assertNotNull(viewModel.uiState.value.game).finished)
        viewModel.resume()
        val game = assertNotNull(viewModel.uiState.value.game)
        assertFalse(game.finished)
        assertEquals(10, game.roundCount)
    }

    @Test
    fun `a tie-break adds a round`() = runTest {
        val viewModel = viewModel(repository(tied))
        assertTrue(assertNotNull(viewModel.uiState.value.game).canTieBreak)
        viewModel.resume()
        val game = assertNotNull(viewModel.uiState.value.game)
        assertFalse(game.finished)
        assertEquals(listOf(11, 11), listOf(game.roundCount, game.next.number))
    }

    @Test
    fun `duplicating keeps the original and opens the copy`() = runTest {
        val repository = repository(tied)
        val viewModel = viewModel(repository)
        viewModel.duplicate()
        val (original, copy) = repository.games.value
        assertTrue(original.isFinished)
        assertFalse(copy.isFinished)
        assertEquals(copy.id, viewModel.openCopy.value)
        viewModel.onNavigated()
        assertNull(viewModel.openCopy.value)
    }

    @Test
    fun `deleting the game closes its screen`() = runTest {
        val repository = repository(running)
        val viewModel = viewModel(repository)
        viewModel.deleteGame()
        assertEquals(listOf(1L), games.deleted)
        repository.games.value = emptyList()
        assertTrue(viewModel.uiState.value.closed)
    }
}
