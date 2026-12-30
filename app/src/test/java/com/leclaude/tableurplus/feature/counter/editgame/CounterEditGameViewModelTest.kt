package com.leclaude.tableurplus.feature.counter.editgame

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.counter.rules.CounterEndChange
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.feature.counter.game.CounterGameViewModel
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.CounterGames.round
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import org.junit.Rule
import org.junit.Test
import org.koin.core.component.get
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CounterEditGameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeCounterRepository(initialGames = listOf(CounterGames.game(round(500, 400, 300))))

    private fun viewModel() =
        CounterEditGameViewModel(SavedStateHandle(mapOf(CounterGameViewModel.GAME_ID to 1L)), repository)

    private val CounterEditGameViewModel.edit get() = assertNotNull(uiState.value.edit)
    private val game: CounterSavedGame get() = repository.games.value.single()

    @Test
    fun `the new end counts from the next round`() {
        val viewModel = viewModel()
        assertEquals(CounterEnd.Target(1000), viewModel.edit.end)
        assertEquals(2, viewModel.edit.nextRound)
        viewModel.setEnd(CounterEnd.RoundCount(5))
        viewModel.save()
        assertTrue(viewModel.uiState.value.saved)
        assertEquals(listOf(CounterEndChange(2, CounterEnd.RoundCount(5))), game.changes)
        assertEquals(CounterEnd.RoundCount(5), viewModel().edit.end)
    }

    @Test
    fun `an end already reached is refused with the minimum`() {
        val viewModel = viewModel()
        viewModel.setEnd(CounterEnd.Target(500))
        assertEquals(501, viewModel.edit.minimum)
        viewModel.save()
        assertFalse(viewModel.uiState.value.saved)
        assertTrue(game.changes.isEmpty())
        viewModel.setEnd(CounterEnd.RoundCount(1))
        assertEquals(2, viewModel.edit.minimum)
        viewModel.setEnd(CounterEnd.Target(501))
        assertTrue(viewModel.edit.canSave)
    }

    @Test
    fun `a failed save is reported, keeps the choice and can be retried`() {
        val viewModel = viewModel()
        viewModel.setEnd(CounterEnd.Manual)
        repository.failing = true
        viewModel.save()
        assertTrue(viewModel.uiState.value.saveFailed)
        assertFalse(viewModel.uiState.value.saved || viewModel.uiState.value.saving)
        assertEquals(CounterEnd.Manual, viewModel.edit.end)
        repository.failing = false
        viewModel.save()
        assertTrue(viewModel.uiState.value.saved)
        assertFalse(viewModel.uiState.value.saveFailed)
    }

    @Test
    fun `a round in progress is announced`() {
        assertFalse(viewModel().edit.roundStarted)
        repository.games.value = listOf(game.copy(draft = CounterRoundDraft(round(12))))
        assertTrue(viewModel().edit.roundStarted)
    }

    @Test
    fun `a finished or missing game closes the screen`() {
        repository.games.value = listOf(game.copy(finish = CounterFinishState(at = 1, manual = true)))
        assertTrue(viewModel().uiState.value.closed)
        repository.games.value = emptyList()
        assertTrue(viewModel().uiState.value.closed)
    }
}
