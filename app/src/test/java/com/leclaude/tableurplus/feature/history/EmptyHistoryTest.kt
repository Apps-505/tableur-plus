package com.leclaude.tableurplus.feature.history

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class EmptyHistoryTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `an empty history proposes a new game`() {
        var asked = 0
        composeRule.setContent {
            HistoryScreen(HistoryUiState(loading = false), HistoryActions(onNewGame = { asked++ }))
        }
        composeRule.onNodeWithText("Aucune partie").assertExists()
        composeRule.onNodeWithText("Nouvelle partie").performClick()
        assertEquals(1, asked)
    }
}
