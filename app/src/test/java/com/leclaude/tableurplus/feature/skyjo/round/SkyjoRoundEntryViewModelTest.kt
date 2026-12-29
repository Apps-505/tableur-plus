package com.leclaude.tableurplus.feature.skyjo.round

import androidx.compose.foundation.layout.size
import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.SkyjoGames.round
import com.leclaude.tableurplus.testing.assertReported
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.Boolean
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SkyjoRoundEntryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()

    private val games = FakeSkyjoRepository(
        initialGames = listOf(SkyjoGames.game(SkyjoGameMode.CLASSIC.settings, round(5, 10, 15), playerCount = 3)),
    )

    private fun viewModel(correction: Boolean) = SkyjoRoundEntryViewModel(
        SavedStateHandle(mapOf("gameId" to 1L, "correction" to correction)),
        FakePlayerRepository(SampleGames.players),
        games,
        errors,
    )

    private val SkyjoRoundEntryViewModel.entry get() = assertNotNull(uiState.value.entry)

    @Test
    fun `a new round is added once complete`() {
        val viewModel = viewModel(correction = false)
        assertEquals(2, viewModel.entry.roundNumber)
        assertEquals(listOf("Camille", "Paul", "Julie"), viewModel.entry.seats.map { it.name })
        viewModel.save()
        assertEquals(1, games.games.value.single().records.size)

        viewModel.setCloser(ids[0])
        ids.take(3).forEach { viewModel.setScore(it, "7") }
        viewModel.setScore(ids[0], "-6")
        viewModel.step(ids[0], -1)
        assertEquals("-7", viewModel.entry.form.scores[ids[0]])
        // Le total part de la manche précédente.
        assertEquals(-2, viewModel.entry.evaluation.previews.getValue(ids[0]).result.totalAfter)
        viewModel.save()
        assertTrue(viewModel.entry.saved)
        assertEquals(round(-7, 7, 7), games.games.value.single().records.last().input)
        // Un second appui n'ajoute rien.
        viewModel.save()
        assertEquals(2, games.games.value.single().records.size)
    }

    @Test
    fun `a failed save is reported, keeps the entry and can be retried`() {
        val viewModel = viewModel(correction = false)
        viewModel.setCloser(ids[0])
        ids.take(3).forEach { viewModel.setScore(it, "7") }
        games.failing = true
        viewModel.save()
        assertTrue(viewModel.entry.saveFailed)
        assertFalse(viewModel.entry.saved || viewModel.entry.saving)
        assertEquals("7", viewModel.entry.form.scores[ids[0]])
        assertEquals(1, games.games.value.single().records.size)
        games.failing = false
        // La saisie est de nouveau gardée au fil de la frappe.
        viewModel.setScore(ids[0], "8")
        assertEquals(8, games.games.value.single().draft.scores[ids[0]])

        viewModel.save()
        assertTrue(viewModel.entry.saved)
        assertFalse(viewModel.entry.saveFailed)
        assertEquals(2, games.games.value.single().records.size)
    }

    @Test
    fun `an entry that cannot be kept is reported`() = runTest {
        val viewModel = viewModel(correction = false)
        games.failing = true
        viewModel.setScore(ids[0], "7")
        errors.assertReported()
        assertEquals("7", viewModel.entry.form.scores[ids[0]])
    }

    @Test
    fun `correcting starts from the last round`() {
        val viewModel = viewModel(correction = true)
        assertEquals(1, viewModel.entry.roundNumber)
        assertTrue(viewModel.entry.correcting)
        assertEquals("15", viewModel.entry.form.scores[ids[2]])
        assertEquals(0, viewModel.entry.evaluation.previews.getValue(ids[2]).result.totalBefore)
        viewModel.setScore(ids[2], "3")
        viewModel.save()
        assertEquals(round(5, 10, 3), games.games.value.single().records.single().input)
    }

    @Test
    fun `an unfinished entry is found again and erased once validated`() {
        val first = viewModel(correction = false)
        first.setScore(ids[1], "12")
        first.setCloser(ids[1])
        val again = viewModel(correction = false)
        assertEquals(SkyjoRoundEntryForm(mapOf(ids[1] to "12"), ids[1]), again.entry.form)
        again.setScore(ids[0], "20")
        again.setScore(ids[2], "13")
        again.save()
        assertEquals(SkyjoRoundDraft.EMPTY, games.games.value.single().draft)
        assertTrue(viewModel(correction = false).entry.form.scores.isEmpty())
    }

    @Test
    fun `deleting the corrected round closes the screen`() = runTest {
        val viewModel = viewModel(correction = true)
        games.failing = true
        viewModel.deleteRound()
        errors.assertReported()
        assertFalse(viewModel.entry.saved || viewModel.entry.saving)
        assertEquals(1, games.games.value.single().records.size)
        games.failing = false
        viewModel.deleteRound()
        assertTrue(viewModel.entry.saved)
        assertTrue(games.games.value.single().records.isEmpty())
        // Plus rien à corriger : une adresse gardée par le navigateur ramène à la partie.
        assertTrue(viewModel(correction = true).uiState.value.closed)
    }

    @Test
    fun `a new round cannot delete the last one`() {
        viewModel(correction = false).deleteRound()
        assertEquals(1, games.games.value.single().records.size)
    }

    @Test
    fun `a correction in progress is not kept`() {
        viewModel(correction = true).setScore(ids[0], "99")
        assertEquals(SkyjoRoundDraft.EMPTY, games.games.value.single().draft)
    }
}
