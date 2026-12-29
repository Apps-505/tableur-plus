package com.leclaude.tableurplus.feature.papayoo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariantChoice
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.feature.papayoo.editgame.PapayooEditGameActions
import com.leclaude.tableurplus.feature.papayoo.editgame.PapayooEditGameLogic
import com.leclaude.tableurplus.feature.papayoo.editgame.PapayooEditGameScreen
import com.leclaude.tableurplus.feature.papayoo.editgame.PapayooEditGameUiState
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetAction
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetDialog
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetRequest
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGameActions
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGameForm
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGamePanel
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGamePanelContent
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGameUiState
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartActions
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartScreen
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartUiMapper
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartUiState
import com.leclaude.tableurplus.testing.SampleGames
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Pari ou points d'une variante refusés : signalés, et bouton bloqué jusqu'à la correction. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h2500dp-xhdpi")
class PapayooWrongPointsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val player = SampleGames.ids[0]
    private var bets by mutableStateOf(mapOf(player to 15))
    private var variants by mutableStateOf(
        PapayooVariants(
            bet = PapayooBetVariant(PapayooBetPenalty.Fixed(30)),
            revenge = PapayooRevengeVariant(40),
        ),
    )

    private fun field(value: String) = composeRule.onNodeWithText(value)

    private fun error(first: Int) = composeRule.onNodeWithText("Un nombre de $first à 250")

    private fun showRoundStart() = composeRule.setContent {
        val game = SampleGames.game(emptyList()).copy(draft = PapayooRoundDraft(bets = bets))
        PapayooRoundStartScreen(
            PapayooRoundStartUiState(loading = false, round = PapayooRoundStartUiMapper.map(game, SampleGames.players)),
            PapayooRoundStartActions(
                onBet = { id, bet -> bets = if (bet == null) bets - id else bets + (id to bet) },
            ),
        )
    }

    @Test
    fun `a bet above 250 is refused until it is corrected`() {
        showRoundStart()
        val next = composeRule.onNodeWithText("Manche jouée : saisir les points")
        next.assertIsEnabled()
        field("15").performTextReplacement("251")
        error(0).assertIsDisplayed()
        next.assertIsNotEnabled()
        assertEquals(15, bets[player])
        field("251").performTextReplacement("250")
        error(0).assertDoesNotExist()
        next.assertIsEnabled()
        assertEquals(250, bets[player])
    }

    @Test
    fun `an empty bet is refused, and removing it unlocks the round`() {
        showRoundStart()
        field("15").performTextClearance()
        error(0).assertIsDisplayed()
        composeRule.onNodeWithText("Manche jouée : saisir les points").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Retirer le pari de Camille").performClick()
        error(0).assertDoesNotExist()
        composeRule.onNodeWithText("Manche jouée : saisir les points").assertIsEnabled()
    }

    @Test
    fun `wrong variant points keep the panel open`() {
        composeRule.setContent {
            PapayooNewGamePanelContent(
                PapayooNewGameUiState(
                    loading = false,
                    form = PapayooNewGameForm.BLANK.copy(variants = PapayooVariantChoice(enabled = true, variants)),
                ),
                PapayooNewGamePanel.VARIANTS,
                PapayooNewGameActions(onVariants = { variants = it }),
            )
        }
        val done = composeRule.onNodeWithText("Terminé")
        field("30").performTextReplacement("251")
        error(0).assertIsDisplayed()
        done.assertIsNotEnabled()
        field("251").performTextReplacement("0")
        done.assertIsEnabled()
        assertEquals(PapayooBetVariant(PapayooBetPenalty.Fixed(0)), variants.bet)

        field("40").performTextReplacement("0")
        error(1).assertIsDisplayed()
        done.assertIsNotEnabled()
        // Variante désactivée : ses points ne comptent plus.
        composeRule.onNodeWithText("Vengeance").performClick()
        done.assertIsEnabled()
    }

    @Test
    fun `wrong variant points block the edit of a game`() {
        composeRule.setContent {
            val game = SampleGames.game(emptyList())
            val form = PapayooEditGameLogic.initialForm(game).copy(
                variantChoice = PapayooVariantChoice(enabled = true, variants),
            )
            PapayooEditGameScreen(
                PapayooEditGameUiState(
                    loading = false,
                    edit = PapayooEditGameLogic.map(form, game, SampleGames.players),
                ),
                PapayooEditGameActions(onVariants = { variants = it }),
            )
        }
        composeRule.onNodeWithText("Enregistrer les changements").assertIsEnabled()
        field("40").performTextClearance()
        error(1).assertIsDisplayed()
        composeRule.onNodeWithText("Enregistrer les changements").assertIsNotEnabled()
        assertEquals(PapayooRevengeVariant(40), variants.revenge)
    }

    /** Téléphone couché : la fenêtre est plus basse que ses choix. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w800dp-h360dp-land-xhdpi")
    fun `the free target stays reachable on a lying phone`() {
        composeRule.setContent {
            PapayooTargetDialog(
                PapayooTargetRequest(1, PapayooTargetAction.DUPLICATE, currentTarget = 350, minimumTarget = 1),
                onConfirm = {},
                onDismiss = {},
            )
        }
        composeRule.onNodeWithText("Autre…").performScrollTo().assertIsDisplayed()
    }
}
