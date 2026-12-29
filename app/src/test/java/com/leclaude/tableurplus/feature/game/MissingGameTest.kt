package com.leclaude.tableurplus.feature.game

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.feature.papayoo.editgame.PapayooEditGameViewModel
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryViewModel
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartViewModel
import com.leclaude.tableurplus.feature.skyjo.editgame.SkyjoEditGameViewModel
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryViewModel
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

/** Adresse d'une partie qui n'existe pas (version web) : l'écran se ferme, au lieu de rester vide. */
class MissingGameTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()
    private val players = FakePlayerRepository(SampleGames.players)
    private val papayoo = FakePapayooRepository(initialGames = listOf(SampleGames.game(emptyList())))
    private val skyjo = FakeSkyjoRepository(initialGames = listOf(SkyjoGames.game(SkyjoGameMode.CLASSIC.settings)))

    private fun handle(gameId: Long) = SavedStateHandle(mapOf("gameId" to gameId))

    /** Écrans fermés pour la partie [gameId]. */
    private fun closed(gameId: Long): Map<String, Boolean> = mapOf(
        "papayoo-manche" to
            PapayooRoundStartViewModel(handle(gameId), players, papayoo, errors).uiState.value.closed,
        "papayoo-saisie" to
            PapayooRoundEntryViewModel(handle(gameId), players, papayoo, errors).uiState.value.closed,
        "papayoo-modifier" to PapayooEditGameViewModel(handle(gameId), players, papayoo).uiState.value.closed,
        "skyjo-saisie" to SkyjoRoundEntryViewModel(handle(gameId), players, skyjo, errors).uiState.value.closed,
        "skyjo-modifier" to SkyjoEditGameViewModel(handle(gameId), players, skyjo).uiState.value.closed,
    )

    @Test
    fun `every entry screen closes when its game does not exist`() = runTest {
        assertEquals(emptySet(), closed(999).filterValues { !it }.keys)
        assertEquals(emptySet(), closed(1).filterValues { it }.keys)
    }
}
