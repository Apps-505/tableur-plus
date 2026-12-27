package com.leclaude.tableurplus.feature.papayoo.editgame

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameViewModel
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SampleGames.round
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PapayooEditGameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository =
        FakePapayooRepository(initialGames = listOf(SampleGames.game(listOf(round(50, 50, 50, 50, 50)))))

    // Créé à la première utilisation, une fois le dispatcher de test installé par la règle.
    private val viewModel by lazy {
        PapayooEditGameViewModel(
            SavedStateHandle(mapOf(PapayooGameViewModel.GAME_ID to 1L)),
            FakePlayerRepository(SampleGames.players),
            repository,
        )
    }

    private val edit get() = assertNotNull(viewModel.uiState.value.edit)
    private val saved get() = repository.games.value.single()

    @Test
    fun `the target, the dealing and the variants are saved for the next round`() {
        viewModel.setTarget("4a20")
        viewModel.setDealer(ids[2])
        viewModel.setRotation(PapayooDealerRotation.COUNTERCLOCKWISE)
        viewModel.setVariantsEnabled(false)
        assertTrue(saved.changes.isEmpty())
        viewModel.save()
        assertTrue(viewModel.uiState.value.saved)
        assertEquals(420, saved.target)
        assertEquals(ids[2], saved.progress.nextRound.dealer)
        assertEquals(PapayooVariants.NONE, saved.changes.single().setup.variants)
    }

    @Test
    fun `a dealer who leaves is to be chosen again`() {
        viewModel.setDealer(ids[1])
        viewModel.unseat(ids[1])
        assertFalse(edit.canSave)
        viewModel.setDealer(ids[0])
        assertTrue(edit.canSave)
        viewModel.save()
        assertFalse(ids[1] in saved.progress.nextRound.players)
    }

    @Test
    fun `players move in the seating order`() {
        viewModel.moveSeat(ids[0], ids[2])
        viewModel.shiftSeat(ids[0], -1)
        assertEquals(listOf(ids[1], ids[0], ids[2]), edit.seats.map { it.player.id }.take(3))
    }

    @Test
    fun `a new player joins at once and a name already used is refused`() {
        viewModel.showNewPlayerDialog(true)
        viewModel.addNewPlayer("Paul", "fox")
        assertEquals(NameError.Taken("Paul"), viewModel.uiState.value.nameError)
        viewModel.addNewPlayer("Max", "fox")
        assertFalse(viewModel.uiState.value.newPlayerDialog)
        assertEquals("Max", edit.seats.last().player.name)
    }

    @Test
    fun `a failed save is reported, keeps the form and can be retried`() {
        viewModel.setTarget("420")
        repository.failing = true
        viewModel.save()
        assertTrue(viewModel.uiState.value.saveFailed)
        assertFalse(viewModel.uiState.value.saved || viewModel.uiState.value.saving)
        assertEquals("420", edit.target)
        assertTrue(saved.changes.isEmpty())
        repository.failing = false
        viewModel.save()
        assertTrue(viewModel.uiState.value.saved)
        assertFalse(viewModel.uiState.value.saveFailed)
    }
}
