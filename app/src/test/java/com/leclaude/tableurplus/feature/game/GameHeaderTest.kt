package com.leclaude.tableurplus.feature.game

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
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

/** Titre d'une partie à côté de trois boutons (« ? », stylo, annuler), les plus nombreux. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GameHeaderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun titleLayout(): TextLayoutResult {
        val state = SkyjoGameUiState(false, SkyjoGameUiMapper.map(SkyjoGames.skyjobar(), SampleGames.players))
        composeRule.setContent { TableurPlusTheme { SkyjoGameScreen(state, SkyjoGameActions()) } }
        composeRule.waitForIdle()
        val results = mutableListOf<TextLayoutResult>()
        val title = composeRule.onNodeWithText("Partie du", substring = true).fetchSemanticsNode()
        assertEquals(true, title.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results))
        return results.single()
    }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h800dp-xhdpi")
    fun `on a small phone, the title takes two lines and keeps its date`() {
        val layout = titleLayout()
        assertEquals(2, layout.lineCount)
        assertFalse(layout.isLineEllipsized(1))
    }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
    fun `on a wider phone, the title stays on one line`() {
        val layout = titleLayout()
        assertEquals(1, layout.lineCount)
        assertFalse(layout.isLineEllipsized(0))
    }
}
