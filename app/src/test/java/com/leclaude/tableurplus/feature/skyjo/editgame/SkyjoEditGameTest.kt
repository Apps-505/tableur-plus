package com.leclaude.tableurplus.feature.skyjo.editgame

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoEditError
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameViewModel
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.SkyjoGames.round
import com.leclaude.tableurplus.ui.format.score
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.junit.Rule
import org.junit.Test
import kotlin.OptIn
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SkyjoEditGameTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val game = SkyjoGames.game(SkyjoGameMode.CLASSIC.settings, round(10, 20, 60), playerCount = 3)
    private val repository = FakeSkyjoRepository(initialGames = listOf(game))

    // Créé à la première utilisation, une fois le dispatcher de test installé par la règle.
    private val viewModel by lazy {
        SkyjoEditGameViewModel(
            SavedStateHandle(mapOf(SkyjoGameViewModel.GAME_ID to 1L)),
            FakePlayerRepository(SampleGames.players),
            repository,
        )
    }

    private val edit get() = assertNotNull(viewModel.uiState.value.edit)
    private val saved get() = repository.games.value.first()

    @Test
    fun `the form starts from the game as it is`() {
        assertEquals(2, edit.nextRound)
        assertEquals(listOf("Camille", "Paul", "Julie"), edit.seats.map { it.player.name })
        assertEquals(listOf("Sam", "Léa"), edit.available.map { it.name })
        assertEquals(30, edit.defaultArrival)
        assertTrue(edit.canSave)
    }

    @Test
    fun `a player who joins starts with the average unless another score is typed`() {
        viewModel.seat(ids[3])
        assertEquals(SkyjoArrivalUi("30", valid = true), edit.seats.last().arrival)
        viewModel.setArrival(ids[3], "")
        assertFalse(edit.canSave)
        viewModel.setArrival(ids[3], "-5")
        viewModel.save()
        assertTrue(viewModel.uiState.value.saved)
        assertEquals(-5, saved.progress.totals[ids[3]])
    }

    @Test
    fun `players move, leave and come back`() {
        viewModel.moveSeat(ids[0], ids[2])
        viewModel.shiftSeat(ids[0], -1)
        viewModel.shiftSeat(ids[1], -1)
        assertEquals(listOf("Paul", "Camille", "Julie"), edit.seats.map { it.player.name })
        viewModel.unseat(ids[1])
        viewModel.unseat(ids[2])
        assertEquals(listOf<SkyjoEditError>(SkyjoEditError.PlayerCount), edit.errors)
        viewModel.seat(ids[2])
        assertNull(edit.seats.last().arrival)
        viewModel.save()
        assertEquals(mapOf(ids[1] to 20), saved.progress.departed)
    }

    @Test
    fun `an end already reached is refused with the minimum`() {
        viewModel.setSettings(SkyjoGameSettings(SkyjoGameEnd.PointLimit(60)))
        assertEquals(listOf<SkyjoEditError>(SkyjoEditError.LimitTooLow(70)), edit.errors)
        viewModel.save()
        assertTrue(saved.changes.isEmpty())
        viewModel.setSettings(SkyjoGameSettings(SkyjoGameEnd.RoundCount(1)))
        assertEquals(listOf<SkyjoEditError>(SkyjoEditError.TooFewRounds(2)), edit.errors)
    }

    @Test
    fun `a failed save is reported, keeps the form and can be retried`() {
        viewModel.seat(ids[3])
        repository.failing = true
        viewModel.save()
        assertTrue(viewModel.uiState.value.saveFailed)
        assertFalse(viewModel.uiState.value.saved || viewModel.uiState.value.saving)
        assertEquals("Sam", edit.seats.last().player.name)
        assertTrue(saved.changes.isEmpty())
        repository.failing = false
        viewModel.save()
        assertTrue(viewModel.uiState.value.saved)
        assertFalse(viewModel.uiState.value.saveFailed)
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
    fun `eliminated players are shown with their round`() {
        val survival = SkyjoGames.survival()
        val ui = SkyjoEditGameLogic.map(SkyjoEditGameLogic.initialForm(survival), survival, SampleGames.players)
        assertEquals(listOf(null, 2, null, null), ui.seats.map { it.eliminatedAt })
    }

    @Test
    fun `an entry in progress is erased only when one of its players leaves`() {
        repository.games.value = listOf(game.copy(draft = SkyjoRoundDraft(mapOf(ids[0] to 12))))
        assertTrue(edit.roundStarted)
        viewModel.seat(ids[3])
        viewModel.unseat(ids[1])
        assertFalse(edit.erasesDraft)
        viewModel.unseat(ids[0])
        assertTrue(edit.erasesDraft)
    }
}
