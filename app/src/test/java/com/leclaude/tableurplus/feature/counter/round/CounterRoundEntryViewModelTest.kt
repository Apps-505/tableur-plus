package com.leclaude.tableurplus.feature.counter.round

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.CounterGames.round
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.assertReported
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CounterRoundEntryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()
    private val repository = FakeCounterRepository(initialGames = listOf(CounterGames.game(round(5, -10, 15))))
    private val game: CounterSavedGame get() = repository.games.value.single()

    private fun viewModel(correction: Boolean) = CounterRoundEntryViewModel(
        SavedStateHandle(mapOf("gameId" to 1L, "correction" to correction)),
        FakePlayerRepository(SampleGames.players),
        repository,
        errors,
    )

    private val CounterRoundEntryViewModel.entry get() = assertNotNull(uiState.value.entry)

    @Test
    fun `a new round is added once every player has a score, zero included`() {
        val viewModel = viewModel(correction = false)
        assertEquals(2, viewModel.entry.roundNumber)
        assertEquals(listOf(5, -10, 15), viewModel.entry.seats.map { it.totalBefore })
        viewModel.setScore(ids[0], "82")
        viewModel.setScore(ids[1], "0")
        viewModel.setScore(ids[2], "-")
        assertEquals("-", viewModel.entry.seats[2].text)
        assertEquals(listOf("Julie"), viewModel.entry.missing)
        viewModel.save()
        assertEquals(1, game.records.size)

        viewModel.setScore(ids[2], "-134")
        assertEquals(-134, viewModel.entry.seats[2].score)
        viewModel.save()
        assertTrue(viewModel.entry.saved)
        assertEquals(round(82, 0, -134), game.records.last().scores)
        // Un second appui n'ajoute rien.
        viewModel.save()
        assertEquals(2, game.records.size)
    }

    @Test
    fun `a failed save is reported, keeps the entry and can be retried`() {
        val viewModel = viewModel(correction = false)
        ids.take(3).forEach { viewModel.setScore(it, "7") }
        repository.failing = true
        viewModel.save()
        assertTrue(viewModel.entry.saveFailed)
        assertFalse(viewModel.entry.saved || viewModel.entry.saving)
        assertEquals("7", viewModel.entry.seats[0].text)
        repository.failing = false
        // La saisie est de nouveau gardée au fil de la frappe.
        viewModel.setScore(ids[0], "8")
        assertEquals(8, game.draft.scores[ids[0]])
        viewModel.save()
        assertTrue(viewModel.entry.saved)
        assertFalse(viewModel.entry.saveFailed)
        assertEquals(round(8, 7, 7), game.records.last().scores)
    }

    @Test
    fun `an entry that cannot be kept is reported`() = runTest {
        val viewModel = viewModel(correction = false)
        repository.failing = true
        viewModel.setScore(ids[0], "7")
        errors.assertReported()
        assertEquals("7", viewModel.entry.seats[0].text)
    }

    @Test
    fun `an unfinished entry is found again and erased once validated`() {
        viewModel(correction = false).setScore(ids[1], "-12")
        val again = viewModel(correction = false)
        assertEquals(listOf("", "-12", ""), again.entry.seats.map { it.text })
        again.setScore(ids[0], "20")
        again.setScore(ids[2], "13")
        again.save()
        assertEquals(CounterRoundDraft.EMPTY, game.draft)
        assertEquals(listOf("", "", ""), viewModel(correction = false).entry.seats.map { it.text })
    }

    @Test
    fun `a round waits for the entry being kept, which would come back in the next one`() {
        val viewModel = viewModel(correction = false)
        val slow = CompletableDeferred<Unit>()
        ids.take(2).forEach { viewModel.setScore(it, "7") }
        repository.beforeDraft = { slow.await() }
        viewModel.setScore(ids[2], "7")
        viewModel.save()
        assertTrue(viewModel.entry.saving)
        slow.complete(Unit)
        assertTrue(viewModel.entry.saved)
        assertEquals(2, game.records.size)
        assertEquals(CounterRoundDraft.EMPTY, game.draft)
    }

    @Test
    fun `correcting starts from the last round and the totals before it`() {
        repository.games.value = listOf(CounterGames.game(round(5, -10, 15), round(100, 20, 0)))
        val viewModel = viewModel(correction = true)
        assertEquals(2, viewModel.entry.roundNumber)
        assertTrue(viewModel.entry.correcting)
        assertEquals(listOf("100", "20", "0"), viewModel.entry.seats.map { it.text })
        assertEquals(listOf(5, -10, 15), viewModel.entry.seats.map { it.totalBefore })
        viewModel.setScore(ids[2], "3")
        assertEquals(CounterRoundDraft.EMPTY, game.draft)
        viewModel.save()
        assertEquals(listOf(round(5, -10, 15), round(100, 20, 3)), game.records.map { it.scores })
    }

    @Test
    fun `deleting the corrected round closes the screen`() = runTest {
        val viewModel = viewModel(correction = true)
        repository.failing = true
        viewModel.deleteRound()
        errors.assertReported()
        assertFalse(viewModel.entry.saved || viewModel.entry.saving)
        repository.failing = false
        viewModel.deleteRound()
        assertTrue(viewModel.entry.saved)
        assertTrue(game.records.isEmpty())
        // Plus rien à corriger : une adresse gardée par le navigateur ramène à la partie.
        assertTrue(viewModel(correction = true).uiState.value.closed)
    }

    @Test
    fun `a new round cannot delete the last one`() {
        viewModel(correction = false).deleteRound()
        assertEquals(1, game.records.size)
    }
}
