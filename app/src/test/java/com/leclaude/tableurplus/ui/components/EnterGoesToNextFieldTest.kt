package com.leclaude.tableurplus.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRules
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryActions
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryForm
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryLogic
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryScreen
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryUi
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryUiState
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartActions
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartScreen
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartUiMapper
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartUiState
import com.leclaude.tableurplus.feature.papayoo.round.PapayooSeatUi
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryActions
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryForm
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryLogic
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryScreen
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryUi
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryUiState
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoSeatUi
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SampleGames.round
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Entrée passe à la case du joueur suivant (docs/REGLES.md, « Saisie des nombres »). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h1400dp-xhdpi")
class EnterGoesToNextFieldTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val names = SampleGames.players.map { it.name }
    private val bets = mapOf(ids[0] to 15, ids[2] to 0, ids[4] to 8)

    private fun field(name: String) = composeRule.onNode(hasSetTextAction() and hasContentDescription(name))

    private fun textOf(name: String) =
        field(name).fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text

    private var papayoo by mutableStateOf(PapayooRoundEntryForm())

    private fun showPapayoo(vararg totals: String) {
        papayoo = PapayooRoundEntryForm(totals = ids.zip(totals.toList()).toMap())
        val seats = SampleGames.players.mapIndexed { index, player -> PapayooSeatUi(player.id, player.name, index) }
        composeRule.setContent {
            val evaluation =
                PapayooRoundEntryLogic.evaluate(papayoo, ids, SampleGames.variants, PapayooSuit.HEARTS, bets)
            val entry =
                PapayooRoundEntryUi(2, false, seats, SampleGames.variants, PapayooSuit.HEARTS, papayoo, evaluation)
            MaterialTheme {
                PapayooRoundEntryScreen(
                    PapayooRoundEntryUiState(loading = false, entry = entry),
                    PapayooRoundEntryActions(
                        onTotal = { id, text -> papayoo = papayoo.copy(totals = papayoo.totals + (id to text)) },
                    ),
                )
            }
        }
    }

    private fun showSkyjo() {
        var form by mutableStateOf(SkyjoRoundEntryForm())
        val seats = SampleGames.players.take(3).mapIndexed { index, player ->
            SkyjoSeatUi(player.id, player.name, index)
        }
        val rules = SkyjoRoundRules(3, seats.map { it.id }, SkyjoGameMode.CLASSIC.settings)
        composeRule.setContent {
            val evaluation = SkyjoRoundEntryLogic.evaluate(form, rules, emptyMap())
            MaterialTheme {
                SkyjoRoundEntryScreen(
                    SkyjoRoundEntryUiState(false, SkyjoRoundEntryUi(3, false, seats, form, evaluation)),
                    SkyjoRoundEntryActions(
                        onScore = { id, text -> form = form.copy(scores = form.scores + (id to text)) },
                    ),
                )
            }
        }
    }

    @Test
    fun `papayoo goes down the table and replaces what a field already holds`() {
        showPapayoo("", "52")
        field(names[0]).performClick()
        field(names[0]).performTextInput("15")
        field(names[0]).performImeAction()

        field(names[1]).assertIsFocused()
        field(names[1]).performTextInput("40")
        assertEquals("40", textOf(names[1]))
    }

    @Test
    fun `papayoo suggestion is only accepted by a second enter`() {
        showPapayoo("15", "52", "6", "")
        field(names[3]).performClick()
        field(names[3]).performTextInput("169")
        field(names[3]).performImeAction()

        field(names[4]).assertIsFocused()
        assertEquals("", textOf(names[4]))

        field(names[4]).performImeAction()
        assertEquals("8", textOf(names[4]))
        field(names[4]).assertIsNotFocused()
    }

    @Test
    fun `skyjo skips the plus and minus buttons with a real keyboard`() {
        showSkyjo()
        field(names[0]).performClick()
        field(names[0]).performTextInput("12")
        field(names[0]).performKeyInput { pressKey(Key.Enter) }
        field(names[1]).assertIsFocused()

        field(names[1]).performKeyInput { pressKey(Key.Enter) }
        field(names[2]).assertIsFocused()

        field(names[2]).performKeyInput { pressKey(Key.Enter) }
        field(names[2]).assertIsNotFocused()
        assertEquals("12", textOf(names[0]))
    }

    @Test
    fun `bets skip the players who do not bet`() {
        val game = SampleGames.game(listOf(round(50, 50, 50, 50, 50)))
            .copy(draft = PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS, bets = bets))
        composeRule.setContent {
            MaterialTheme {
                PapayooRoundStartScreen(
                    PapayooRoundStartUiState(false, PapayooRoundStartUiMapper.map(game, SampleGames.players)),
                    PapayooRoundStartActions(),
                )
            }
        }
        val first = hasSetTextAction() and hasText("15")
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(first)
        composeRule.onNode(first).performClick()
        composeRule.onNode(first).performImeAction()

        composeRule.onNode(hasSetTextAction() and hasText("0")).assertIsFocused().performTextInput("30")
        composeRule.onNode(hasSetTextAction() and hasText("30")).assertIsFocused()
    }
}
