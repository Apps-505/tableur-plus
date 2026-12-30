package com.leclaude.tableurplus.feature.counter.round

import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.screenshots.SMALL_PHONE
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/** Saisie d'une manche à l'écran : touches, Entrée et message de ce qui manque. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // Vraies polices : la largeur des totaux décide de leur affichage.
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class CounterRoundEntryScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val names = SampleGames.players.take(3).map { it.name }
    private var texts by mutableStateOf(listOf("", "", ""))

    private fun field(name: String) = composeRule.onNode(hasSetTextAction() and hasContentDescription(name))

    /** Textes annoncés par les cases, une fois l'écran à jour. */
    private fun entered(): List<String> {
        composeRule.waitForIdle()
        return texts
    }

    private fun change(id: PlayerId, edit: (String) -> String) {
        texts = texts.mapIndexed { index, text -> if (ids[index] == id) edit(text) else text }
    }

    private fun show(vararg totals: Int) = composeRule.setContent {
        val seats = names.mapIndexed { index, name ->
            CounterSeatUi(ids[index], name, index, totals[index], texts[index])
        }
        TableurPlusTheme(darkTheme = false) {
            CounterRoundEntryScreen(
                CounterRoundEntryUiState(loading = false, entry = CounterRoundEntryUi(4, false, seats)),
                CounterRoundEntryActions(
                    onScore = { id, text -> change(id) { text } },
                ),
            )
        }
    }

    @Test
    fun `the minus key starts a negative score, typed after it`() {
        show(0, 0, 0)
        composeRule.onNodeWithContentDescription("Retirer 1 au score de ${names[0]}").performClick()
        assertEquals("-", entered()[0])
        field(names[0]).performTextInput("135")
        assertEquals("-135", entered()[0])
        composeRule.onNodeWithContentDescription("Ajouter 1 au score de ${names[0]}").performClick()
        assertEquals("-134", entered()[0])
    }

    /** Case touchée à gauche du signe : le curseur est devant lui. */
    @Test
    fun `a score typed before the lone minus sign stays negative`() {
        show(0, 0, 0)
        composeRule.onNodeWithContentDescription("Retirer 1 au score de ${names[0]}").performClick()
        field(names[0]).performTextInputSelection(TextRange.Zero)
        field(names[0]).performTextInput("2")
        field(names[0]).performTextInput("0")
        assertEquals("-20", entered()[0])
    }

    @Test
    fun `enter goes to the next field and typing replaces what it holds`() {
        texts = listOf("", "52", "")
        show(0, 0, 0)
        field(names[0]).performClick()
        field(names[0]).performTextInput("15")
        field(names[0]).performImeAction()
        field(names[1]).assertIsFocused()
        field(names[1]).performTextInput("40")
        assertEquals(listOf("15", "40", ""), entered())
        // Avec un vrai clavier, les touches « − » et « + » sont sautées.
        field(names[1]).performKeyInput { pressKey(Key.Enter) }
        field(names[2]).assertIsFocused()
        field(names[2]).performImeAction()
        field(names[2]).assertIsNotFocused()
    }

    @Test
    fun `letters and a fifth digit are refused, a typed minus is kept`() {
        show(0, 0, 0)
        field(names[0]).performTextInput("-1a23456")
        assertEquals("-1234", entered()[0])
        field(names[1]).performTextInput("abc")
        assertEquals("", entered()[1])
    }

    @Test
    fun `the button waits for every score and says who has none`() {
        show(0, 0, 0)
        composeRule.onNodeWithText("Il manque le score de Camille, Paul et Julie.").assertExists()
        composeRule.onNodeWithText("Valider la manche").assertIsNotEnabled()
        field(names[0]).performTextInput("0")
        field(names[1]).performTextInput("0")
        field(names[2]).performTextInput("-")
        composeRule.onNodeWithText("Il manque le score de Julie.").assertExists()
        composeRule.onNodeWithText("Valider la manche").assertIsNotEnabled()
        field(names[2]).performTextInput("5")
        composeRule.onNodeWithText("Il manque", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Valider la manche").assertIsEnabled()
    }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun `the former total is left out when both do not fit`() {
        texts = listOf("82", "-9999", "")
        show(604, -10_500, -310)
        composeRule.onNodeWithText("604 → 686").assertExists()
        composeRule.onNodeWithText("→ −20499").assertExists()
        composeRule.onNodeWithText("Total : −310").assertExists()
    }
}
