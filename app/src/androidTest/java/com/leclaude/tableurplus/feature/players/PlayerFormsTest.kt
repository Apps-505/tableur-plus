package com.leclaude.tableurplus.feature.players

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

/** Vraies fenêtres des joueurs, testées sur l'émulateur (en anglais) : Robolectric se bloque sur leur saisie. */
@RunWith(AndroidJUnit4::class)
class PlayerFormsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val saved = mutableListOf<Pair<String, String>>()
    private var deleted = 0

    private fun showSheet(gamesPlayed: Int) = composeRule.setContent {
        TableurPlusTheme {
            EditPlayerSheet(
                player = PlayerRowUi(PlayerId(1), "Paul", "fox", colorIndex = 0, gamesPlayed = gamesPlayed),
                error = null,
                onSave = { name, icon -> saved += name to icon },
                onDelete = { deleted++ },
                onDismiss = {},
            )
        }
    }

    @Test
    fun theTypedNameAndTheIconAreConfirmed() {
        composeRule.setContent {
            TableurPlusTheme {
                NewPlayerDialog(
                    error = null,
                    onConfirm = { name, icon -> saved += name to icon },
                    onDismiss = {},
                    initialIcon = "fox",
                )
            }
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("Camille")
        composeRule.onNodeWithText("Add").performClick()
        composeRule.runOnIdle { assertEquals(listOf("Camille" to "fox"), saved) }
    }

    @Test
    fun theSheetChangesTheNameAndTheIcon() {
        showSheet(gamesPlayed = 2)
        composeRule.onNodeWithText("Delete this player").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("raccoon", ignoreCase = true).performClick()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("Paula")
        composeRule.onNodeWithText("Save").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(listOf("Paula" to "raccoon"), saved) }
    }

    @Test
    fun deletingAsksForConfirmation() {
        showSheet(gamesPlayed = 0)
        composeRule.onNodeWithText("Delete this player").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete Paul?").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(0, deleted) }
        composeRule.onNodeWithText("Delete").performClick()
        composeRule.runOnIdle { assertEquals(1, deleted) }
    }
}
