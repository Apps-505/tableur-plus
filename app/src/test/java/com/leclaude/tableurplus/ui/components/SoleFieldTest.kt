package com.leclaude.tableurplus.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.feature.players.NewPlayerForm
import com.leclaude.tableurplus.feature.series.SeriesNameForm
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Fenêtres à une seule case et zones d'appui (docs/REGLES.md, § 4). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class SoleFieldTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val field get() = composeRule.onNode(hasSetTextAction())
    private var done = 0

    @Test
    fun `a number is typed at once, over the former one, and Enter validates`() {
        var value by mutableStateOf("350")
        composeRule.setContent { SoleNumberField(value, { value = it }, label = "Points", onDone = { done++ }) }
        field.assertIsFocused().performTextInput("42,0")
        assertEquals("420", value)
        field.performImeAction()
        assertEquals(1, done)
    }

    @Test
    fun `the name of a new player is typed at once and Enter adds it`() {
        composeRule.setContent {
            NewPlayerForm("Paul", "fox", null, onName = {}, onIcon = {}, onConfirm = { done++ }, onDismiss = {})
        }
        field.assertIsFocused().performImeAction()
        assertEquals(1, done)
    }

    @Test
    fun `the name of a series is completed at once and Enter saves it`() {
        var name by mutableStateOf("Été")
        composeRule.setContent {
            SeriesNameForm("Renommer", "Enregistrer", name, null, { name = it }, { done++ }, onDismiss = {})
        }
        field.assertIsFocused().performTextInput(" 2026")
        assertEquals("Été 2026", name)
        field.performImeAction()
        assertEquals(1, done)
    }

    @Test
    fun `choices are at least 48 dp high`() {
        composeRule.setContent { ChoiceRow(listOf(1 to "Total", 2 to "Détail"), selected = 1, onSelect = {}) }
        composeRule.onNodeWithText("Total").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `lines to tick are at least 48 dp high`() {
        composeRule.setContent { ChoiceLine("350", selected = true, enabled = true, onSelect = {}) }
        composeRule.onNodeWithText("350").assertHeightIsAtLeast(48.dp)
    }
}
