package com.leclaude.tableurplus.feature.skyjo.game

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class SkyjoGameDuplicateTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a game in progress can be duplicated from its screen`() {
        var copies = 0
        val game = SkyjoGameUiMapper.map(SkyjoGames.skyjobar(), SampleGames.players)
        composeRule.setContent {
            MaterialTheme {
                SkyjoGameScreen(
                    SkyjoGameUiState(loading = false, game = game),
                    SkyjoGameActions(onDuplicate = { copies++ }),
                )
            }
        }
        composeRule.onNode(hasScrollToKeyAction()).performScrollToKey("delete")
        composeRule.onNodeWithText("Dupliquer").performClick()
        assertEquals(1, copies)
    }
}
