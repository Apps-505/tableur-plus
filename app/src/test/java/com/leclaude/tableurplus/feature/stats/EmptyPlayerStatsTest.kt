package com.leclaude.tableurplus.feature.stats

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.players.PlayerRowUi
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class EmptyPlayerStatsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a player without any game is proposed a new one`() {
        val camille = PlayerRowUi(PlayerId(1), "Camille", "fox", colorIndex = 0, gamesPlayed = 0)
        var asked = 0
        composeRule.setContent {
            PlayerStatsScreen(
                state = PlayerStatsUiState(loading = false, player = camille),
                onBack = {},
                onEdit = {},
                onSelect = {},
                onOpenAchievements = {},
                onNewGame = { asked++ },
            )
        }
        composeRule.onNodeWithText("Aucune partie jouée").assertExists()
        composeRule.onNodeWithText("Nouvelle partie").performClick()
        assertEquals(1, asked)
    }
}
