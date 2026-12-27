package com.leclaude.tableurplus.feature.game

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameActions
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameScreen
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiMapper
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiState
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameActions
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameScreen
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameUiMapper
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameUiState
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertTrue

/** Manche suivante en haut de la partie, une seule fois (docs/REGLES.md, « Partie en cours »). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h2400dp-xhdpi")
class NextRoundOnTopTest {

    @get:Rule
    val composeRule = createComposeRule()

    /** Écran assez haut pour tout montrer : un second bouton, en bas, se verrait. */
    private fun check(button: String, screen: @Composable () -> Unit) {
        composeRule.setContent { MaterialTheme(content = screen) }
        composeRule.onNodeWithText("Supprimer la partie").assertIsDisplayed()
        composeRule.onAllNodesWithText(button).assertCountEquals(1)
        val top = composeRule.onNodeWithText(button).getBoundsInRoot().bottom
        assertTrue(top < composeRule.onNodeWithText("1.").getBoundsInRoot().top)
    }

    @Test
    fun papayoo() {
        val game = SampleGames.game(List(3) { SampleGames.round(45, 45, 60, 75, 25, payooOne = 0) })
        val state = PapayooGameUiState(loading = false, game = PapayooGameUiMapper.map(game, SampleGames.players))
        check("Lancer la manche 4") { PapayooGameScreen(state, PapayooGameActions()) }
    }

    @Test
    fun skyjo() {
        val saved = SkyjoGames.skyjobar()
        val state = SkyjoGameUiState(loading = false, game = SkyjoGameUiMapper.map(saved, SampleGames.players))
        val next = checkNotNull(state.game).nextRound
        check("Saisir la manche $next") { SkyjoGameScreen(state, SkyjoGameActions()) }
    }
}
