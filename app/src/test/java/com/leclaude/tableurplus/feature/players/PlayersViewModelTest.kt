package com.leclaude.tableurplus.feature.players

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PlayersViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val camille = Player(PlayerId(1), "Camille", "fox")
    private val paul = Player(PlayerId(2), "Paul", "octopus")
    private val repository = FakePlayerRepository(listOf(camille, paul), mapOf(camille.id to 3))
    private val viewModel by lazy { PlayersViewModel(repository) }
    private val state get() = viewModel.uiState.value

    private fun test(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.dispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        block()
    }

    @Test
    fun `players show their games, and only those without any can be deleted`() = test {
        assertEquals(listOf("Camille" to 3, "Paul" to 0), state.players.map { it.name to it.gamesPlayed })
        assertEquals(listOf(false, true), state.players.map { it.canBeDeleted })
    }

    @Test
    fun `a refused name keeps the window open, an accepted one closes it`() = test {
        viewModel.openEditor(PlayerEditor.New)
        viewModel.addPlayer(" ", "owl")
        assertEquals(NameError.Blank, state.nameError)
        viewModel.addPlayer("paul", "owl")
        assertEquals(NameError.Taken("paul"), state.nameError)
        assertEquals(PlayerEditor.New, state.editor)

        viewModel.addPlayer("Inès", "owl")
        assertNull(state.editor)
        assertNull(state.nameError)
        assertEquals("owl", state.players.last().icon)
    }

    @Test
    fun `tapping twice adds only one player`() = test {
        viewModel.openEditor(PlayerEditor.New)
        // Dans une coroutine, l'enregistrement est suspendu entre les deux appuis.
        launch {
            viewModel.addPlayer("Inès", "owl")
            viewModel.addPlayer("Inès", "owl")
        }.join()
        testScheduler.advanceUntilIdle()
        assertEquals(1, state.players.count { it.name == "Inès" })
        assertNull(state.editor)
    }

    @Test
    fun `a player is edited then deleted`() = test {
        viewModel.openEditor(PlayerEditor.Edit(state.players[1]))
        viewModel.updatePlayer(paul.id, "Paula", "owl")
        assertNull(state.editor)
        assertEquals("Paula" to "owl", state.players[1].let { it.name to it.icon })

        viewModel.deletePlayer(paul.id)
        assertEquals(listOf("Camille"), state.players.map { it.name })
    }

    @Test
    fun `closing the window forgets the refused name`() = test {
        viewModel.openEditor(PlayerEditor.New)
        viewModel.addPlayer("", "owl")
        viewModel.closeEditor()
        viewModel.openEditor(PlayerEditor.New)
        assertNull(state.nameError)
        assertFalse(state.loading)
        assertTrue(state.editor is PlayerEditor.New)
    }
}
