package com.leclaude.tableurplus.feature.papayoo.game

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.round
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class PapayooGameFinishScrollTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val inProgress = SampleGames.game(List(3) { round(45, 45, 60, 75, 25, payooOne = 0) })
    private val finished = inProgress.copy(finish = PapayooFinishState(at = 3, manual = true))

    @Test
    fun `finishing a game from the bottom of the screen shows the winner`() {
        var game by mutableStateOf(inProgress)
        composeRule.setContent {
            MaterialTheme {
                val state =
                    PapayooGameUiState(loading = false, game = PapayooGameUiMapper.map(game, SampleGames.players))
                PapayooGameScreen(state, PapayooGameActions())
            }
        }
        composeRule.onNode(hasScrollToKeyAction()).performScrollToKey("actions")

        game = finished

        composeRule.onNodeWithText("Partie terminée").assertIsDisplayed()
    }
}
