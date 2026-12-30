package com.leclaude.tableurplus.feature.skullking.round

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames.line
import com.leclaude.tableurplus.testing.SkullKingSampleGames.round
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Une manche saisie à l'écran, des mises à la validation, avec ce que l'écran dit à chaque étape. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class SkullKingRoundEntryScreenTest {

    @get:Rule(order = 0)
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private lateinit var repository: FakeSkullKingRepository

    private fun show(variants: SkullKingVariants = SkullKingVariants(), playerCount: Int = 3) {
        val rounds = if (playerCount == 3) SkullKingSampleGames.fiveRounds else emptyList()
        repository = FakeSkullKingRepository(listOf(SkullKingSampleGames.game(rounds, variants, playerCount)))
        val viewModel = SkullKingRoundEntryViewModel(
            SavedStateHandle(mapOf("gameId" to 1L, "correction" to false)),
            FakePlayerRepository(SampleGames.players),
            repository,
            ActionErrors(),
        )
        composeRule.setContent {
            val state by viewModel.uiState.collectAsState()
            TableurPlusTheme(darkTheme = false) {
                SkullKingRoundEntryScreen(
                    state,
                    SkullKingRoundEntryActions(
                        onBid = viewModel::setBid,
                        onBidsConfirmed = viewModel::confirmBids,
                        onTricks = viewModel::setTricks,
                        onBonus = viewModel::setBonus,
                        onLostTrick = viewModel::setLostTrick,
                        onSave = viewModel::save,
                    ),
                )
            }
        }
    }

    private fun field(name: String) = composeRule.onNode(hasSetTextAction() and hasContentDescription(name))

    private fun text(text: String) = composeRule.run {
        onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
        onNodeWithText(text)
    }

    @Test
    fun `a round from the bids to the last total`() {
        show()
        text("6 cartes chacun · Camille commence").assertExists()
        text("Donneur : Julie").assertExists()
        text("Il manque la mise de Camille, Paul et Julie.").assertExists()
        field("Mise de Camille").performTextInput("2")
        field("Mise de Camille").performImeAction()
        field("Mise de Paul").assertIsFocused()
        composeRule.onNodeWithContentDescription("Mise de Paul : ajouter 1").performClick()
        text("Manche jouée : saisir les plis").assertIsNotEnabled()
        field("Mise de Julie").performTextInput("7")
        text("La mise de Julie doit être entre 0 et 6.").assertExists()
        field("Mise de Julie").performTextReplacement("4")
        text("Mises : 7 pour 6 plis").assertExists()
        text("Manche jouée : saisir les plis").assertIsEnabled().performClick()

        text("0 pli sur 6").assertExists()
        text("Il manque les plis de Camille, Paul et Julie.").assertExists()
        field("Plis de Camille").performTextInput("1")
        text("Mise ratée, écart de 1").assertExists()
        field("Plis de Paul").performTextInput("1")
        field("Plis de Paul").performImeAction()
        field("Bonus de Paul").assertIsFocused()
        field("Bonus de Paul").performTextInput("15")
        text("Le bonus de Paul doit être un multiple de 10, 240 au plus.").assertExists()
        composeRule.onNodeWithContentDescription("Bonus de Paul : ajouter 10").performClick()
        text("+40").assertExists()
        field("Plis de Julie").performTextInput("5")
        text("7 plis saisis : il en faut 6.").assertExists()
        composeRule.onNodeWithContentDescription("Plis de Julie : retirer 1").performClick()
        text("Valider la manche").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(
            round(line(2, 1), line(1, 1, 20), line(4, 4)),
            repository.games.value.single().records.last().input,
        )
    }

    @Test
    fun `the bids can be changed after the tricks, which are kept`() {
        show()
        listOf("Camille" to "2", "Paul" to "1", "Julie" to "4").forEach { (name, bid) ->
            field("Mise de $name").performTextInput(bid)
        }
        text("Manche jouée : saisir les plis").performClick()
        field("Plis de Camille").performTextInput("1")
        text("Modifier les mises").performClick()
        field("Mise de Camille").performTextReplacement("0")
        text("Manche jouée : saisir les plis").performClick()
        text("1 pli sur 6").assertExists()
        text("Mise à zéro ratée").assertExists()
        text("−60").assertExists()
    }

    @Test
    fun `a lost trick is ticked only with its card`() {
        show(SkullKingVariants(kraken = true))
        composeRule.onNodeWithText("Baleine", substring = true).assertDoesNotExist()
        listOf("Camille", "Paul", "Julie").forEach { field("Mise de $it").performTextInput("2") }
        text("Manche jouée : saisir les plis").performClick()
        listOf("Camille" to "2", "Paul" to "2", "Julie" to "1").forEach { (name, tricks) ->
            field("Plis de $name").performTextInput(tricks)
        }
        text("5 plis saisis : il en faut 6.").assertExists()
        composeRule.onNodeWithText("Baleine", substring = true).assertDoesNotExist()
        text("1 pli détruit par le Kraken").performClick()
        composeRule.onNodeWithText("5 plis saisis", substring = true).assertDoesNotExist()
        text("Valider la manche").assertIsEnabled()
    }

    @Test
    fun `with two players the rest goes to the ghost, without anything to tick`() {
        show(SkullKingVariants(kraken = true, whiteWhale = true), playerCount = 2)
        listOf("Camille", "Paul").forEach { field("Mise de $it").performTextInput("0") }
        text("Manche jouée : saisir les plis").performClick()
        listOf("Camille", "Paul").forEach { field("Plis de $it").performTextInput("0") }
        text("1 pli pour le fantôme").assertExists()
        composeRule.onNodeWithText("Kraken", substring = true).assertDoesNotExist()
        text("Valider la manche").assertIsEnabled()
    }
}
