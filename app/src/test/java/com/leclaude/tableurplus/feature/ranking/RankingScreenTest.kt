package com.leclaude.tableurplus.feature.ranking

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.stats.RankingSort
import com.leclaude.tableurplus.testing.RankingSamples
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/** Gestes de la page Classement. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w360dp-h900dp-xhdpi")
class RankingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<Any?>()

    private fun show() = composeRule.setContent {
        TableurPlusTheme {
            RankingScreen(
                state = RankingSamples.state(),
                onBack = {},
                onSelectGame = events::add,
                onSelectPeriod = events::add,
                onSelectSort = events::add,
                onOpenPlayer = events::add,
            )
        }
    }

    private fun line(name: String) = composeRule.onNodeWithContentDescription("$name, rang", substring = true)

    /** Le résultat du glissement est vérifié par une capture (RankingScreenshotTest). */
    @Test
    fun `sliding the table opens no player`() {
        show()
        line("Hugo").performTouchInput { swipeLeft() }
        line("Hugo").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertEquals(emptyList<Any?>(), events)
    }

    @Test
    fun `a line is read with its rank, its wins, its games and its average place`() {
        show()
        composeRule.onNodeWithContentDescription(
            "Hugo, rang 5, 20 %, 2 victoires sur 10 parties terminées, Place moyenne : 3,0",
        ).assertIsDisplayed()
    }

    @Test
    fun `players of the podium, of the table and without a rank open their statistics`() {
        show()
        composeRule.onNodeWithContentDescription("Camille, rang 1, 38 %").performClick()
        line("Hugo").performClick()
        composeRule.onNodeWithText("Sam", useUnmergedTree = true).performClick()
        assertEquals(listOf<Any?>(PlayerId(1), PlayerId(6), PlayerId(9)), events)
    }

    @Test
    fun `the choices are reported`() {
        show()
        composeRule.onNodeWithText("Skyjo").performClick()
        composeRule.onNodeWithText("Année").performClick()
        composeRule.onNodeWithText("Victoires").performClick()
        assertEquals(listOf<Any?>(PlayableGame.SKYJO, RankingPeriod.THIS_YEAR, RankingSort.WINS), events)
    }
}
