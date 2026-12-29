package com.leclaude.tableurplus.feature.game

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameActions
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameScreen
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameUiMapper
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameUiState
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Haut d'une partie : titre sur une ligne, règles sous l'icône du jeu, correction de la dernière manche. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w360dp-h800dp-xhdpi")
class GameHeaderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var opened = ""

    private fun show(game: SkyjoSavedGame) {
        val state = SkyjoGameUiState(false, SkyjoGameUiMapper.map(game, SampleGames.players))
        val actions = SkyjoGameActions(
            onBack = { opened = "retour" },
            onCorrectLastRound = { opened = "correction" },
            onEditGame = { opened = "modification" },
            onEnterRound = { opened = "saisie" },
        )
        composeRule.setContent { TableurPlusTheme { SkyjoGameScreen(state, actions) } }
        composeRule.waitForIdle()
    }

    private fun button(description: String): SemanticsNodeInteraction =
        composeRule.onNodeWithContentDescription(description, substring = true)
            .assertTouchWidthIsEqualTo(48.dp).assertTouchHeightIsEqualTo(48.dp)

    @Test
    fun `on a small phone, the title stays on one line`() {
        show(SkyjoGames.skyjobar())
        val results = mutableListOf<TextLayoutResult>()
        val title = composeRule.onNodeWithText("Partie du", substring = true).fetchSemanticsNode()
        assertEquals(true, title.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results))
        val layout = results.single()
        assertEquals(1, layout.lineCount)
        assertFalse(layout.isLineEllipsized(0))
    }

    @Test
    fun `the whole back area works, even beyond the cards`() {
        show(SkyjoGames.skyjobar())
        button("Retour").performTouchInput { click(centerLeft.copy(x = 2f)) }
        assertEquals("retour", opened)
    }

    @Test
    fun `the icon of the game opens its rules`() {
        show(SkyjoGames.skyjobar())
        button("Rappel des règles").performTouchInput { click(centerLeft.copy(x = 2f)) }
        composeRule.onNodeWithText("OK").assertExists()
    }

    @Test
    fun `the last round and the game are corrected from two separate buttons`() {
        show(SkyjoGames.skyjobar())
        composeRule.onNodeWithText("Manche 4", substring = true).performClick()
        assertEquals("correction", opened)
        button("Modifier la partie").performClick()
        assertEquals("modification", opened)
    }

    @Test
    fun `nothing to correct before the first round`() {
        show(SkyjoGames.game(SkyjoGameMode.CLASSIC.settings))
        composeRule.onNodeWithText("Corriger").assertDoesNotExist()
        composeRule.onNodeWithText("Saisir la manche 1").performClick()
        assertEquals("saisie", opened)
    }

    @Test
    fun `a finished game is corrected from its table`() {
        show(SkyjoGames.skyjobar().copy(finish = SkyjoFinishState(at = 4, manual = true)))
        composeRule.onNodeWithText("Corriger").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Modifier la partie").assertDoesNotExist()
        val hint = "Toucher la dernière manche pour la corriger ou la supprimer"
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(hint))
        composeRule.onNodeWithText(hint).assertExists()
    }
}
