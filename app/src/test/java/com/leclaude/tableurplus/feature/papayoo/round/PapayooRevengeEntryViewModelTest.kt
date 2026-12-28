package com.leclaude.tableurplus.feature.papayoo.round

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Saisie avec la variante « Vengeance » : l'aperçu annonce le score qui sera enregistré. */
class PapayooRevengeEntryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val players = FakePlayerRepository(SampleGames.players)

    private fun repository(vararg papayoos: Pair<Int, Int>) =
        FakePapayooRepository(initialGames = listOf(SampleGames.revengeGame(*papayoos)))

    private fun viewModel(games: FakePapayooRepository, correction: Boolean = false) = PapayooRoundEntryViewModel(
        SavedStateHandle(mapOf("gameId" to 1L, "correction" to correction)),
        players,
        games,
        ActionErrors(),
    )

    private fun PapayooRoundEntryViewModel.entry() = assertNotNull(uiState.value.entry)

    @Test
    fun `the preview of a new round is the saved score`() {
        val games = repository(0 to 3)
        val viewModel = viewModel(games)
        ids.forEach { viewModel.setTotal(it, "50") }
        viewModel.setPapayooHolder(ids[0])
        assertNull(viewModel.entry().evaluation.score)
        viewModel.setPapayooGiver(ids[3])
        assertEquals(20, viewModel.entry().evaluation.revenge?.points)
        assertEquals(70, viewModel.entry().evaluation.score?.totalOf(ids[0]))
        viewModel.save()
        val progress = games.games.value.single().progress
        assertEquals(120, progress.totals.getValue(ids[0]))
        assertEquals(ids[3], progress.rounds.last().record.input.papayooGiver)
    }

    @Test
    fun `a correction uses the revenges pending before the round`() {
        val games = repository(0 to 3, 3 to 0)
        val viewModel = viewModel(games, correction = true)
        assertEquals(ids[3], viewModel.entry().form.papayooGiver)
        assertEquals(70, viewModel.entry().evaluation.score?.totalOf(ids[0]))
        viewModel.setPapayooGiver(ids[1])
        assertNull(viewModel.entry().evaluation.revenge)
        viewModel.save()
        assertEquals(100, games.games.value.single().progress.totals.getValue(ids[0]))
    }

    @Test
    fun `who played the papayoo is found again in both modes, and can be cleared`() {
        val games = repository()
        viewModel(games).setPapayooGiver(ids[2])
        val again = viewModel(games)
        assertEquals(ids[2], again.entry().form.papayooGiver)
        again.setMode(PapayooEntryMode.DETAIL)
        assertEquals(ids[2], viewModel(games).entry().form.papayooGiver)
        again.setPapayooGiver(ids[2])
        assertNull(viewModel(games).entry().form.papayooGiver)
    }
}
