package com.leclaude.tableurplus.feature.papayoo.game

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.feature.papayoo.round.PapayooPassDirection
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Textes du rappel : les règles de base, puis seulement les variantes actives. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class PapayooRulesDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val base = PapayooRulesUi(350, 1, 4, PapayooPassDirection.Left, false, PapayooVariants.NONE)

    private fun show(rules: PapayooRulesUi) =
        composeRule.setContent { TableurPlusTheme { PapayooRulesDialog(rules, onDismiss = {}) } }

    private fun count(text: String) = composeRule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().size

    private fun assertShown(vararg texts: String) = texts.forEach { assertEquals(1, count(it), it) }

    /** Titres affichés parmi ceux des variantes, et leur repère. */
    private fun shownVariants() = listOf(VARIANTS, GRAND_SLAM, PAYOO_ONE, BET, ROTATION, EXACT_SCORE, REVENGE)
        .filter { composeRule.onAllNodes(hasText(it)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun `base rules only`() {
        show(base)
        assertShown("le 7 de la couleur donnée par le dé : 40 points. Total d’une manche : 250.")
        assertShown("350 points. La partie s’arrête", "Manche 1 : 4 cartes à donner, à gauche.")
        assertEquals(emptyList(), shownVariants())
        assertEquals(0, count("Cartes retirées"))
    }

    @Test
    fun `grand slam only`() {
        show(base.copy(variants = PapayooVariants(grandSlam = true)))
        assertEquals(listOf(VARIANTS, GRAND_SLAM), shownVariants())
        assertEquals(0, count("garde son −10"))
    }

    @Test
    fun `payoo 1 only`() {
        show(base.copy(variants = PapayooVariants(payooOneBonus = true)))
        assertEquals(listOf(VARIANTS, PAYOO_ONE), shownVariants())
    }

    @Test
    fun `grand slam with the payoo 1 keeps its bonus`() {
        show(base.copy(variants = PapayooVariants(grandSlam = true, payooOneBonus = true)))
        assertEquals(listOf(VARIANTS, GRAND_SLAM, PAYOO_ONE), shownVariants())
        assertShown("il garde son −10")
    }

    @Test
    fun `exact score only`() {
        show(base.copy(variants = PapayooVariants(exactScore = true)))
        assertEquals(listOf(VARIANTS, EXACT_SCORE), shownVariants())
    }

    @Test
    fun `revenge only, with its points`() {
        show(base.copy(variants = PapayooVariants(revenge = PapayooRevengeVariant(35))))
        assertEquals(listOf(VARIANTS, REVENGE), shownVariants())
        assertShown("l’autre prend 35 points de plus par Papayoo à venger")
    }

    private fun showBet(penalty: PapayooBetPenalty) {
        show(base.copy(variants = PapayooVariants(bet = PapayooBetVariant(penalty))))
        assertEquals(listOf(VARIANTS, BET), shownVariants())
    }

    @Test
    fun `bet with a fixed penalty`() {
        showBet(PapayooBetPenalty.Fixed(30))
        assertShown("Annonce ratée : 30 points en plus.")
    }

    @Test
    fun `bet without penalty`() {
        showBet(PapayooBetPenalty.Fixed(0))
        assertShown("Annonce ratée : pas de pénalité.")
    }

    @Test
    fun `bet with a penalty equal to the announce`() {
        showBet(PapayooBetPenalty.EqualToBet)
        assertShown("Annonce ratée : autant de points en plus.")
    }

    private fun showRotation(rotation: PapayooPassRotation, direction: PapayooPassDirection?, nextRound: Int? = 2) {
        val variants = PapayooVariants(passRotation = rotation)
        show(base.copy(nextRound = nextRound, direction = direction, variants = variants))
        assertEquals(listOf(VARIANTS, ROTATION), shownVariants())
    }

    @Test
    fun `left then right`() {
        showRotation(PapayooPassRotation.LeftRight(), PapayooPassDirection.Right)
        assertShown("Manche 2 : 4 cartes à donner, à droite.", "Gauche, puis droite, et ainsi de suite.")
    }

    @Test
    fun `left, right, then a round without pass`() {
        showRotation(PapayooPassRotation.LeftRight(withNoPassRound = true), PapayooPassDirection.None, nextRound = 3)
        assertShown("Manche 3 : pas d’écart.", "Gauche, droite, puis une manche sans écart.")
    }

    @Test
    fun `progressive rotation`() {
        showRotation(PapayooPassRotation.Progressive, PapayooPassDirection.LeftPlus(1))
        assertShown("Manche 2 : 4 cartes à donner, gauche +1.", "jusqu’au voisin de droite")
    }

    @Test
    fun `finished game with a rotation`() {
        showRotation(PapayooPassRotation.Progressive, direction = null, nextRound = null)
        assertEquals(1, composeRule.onAllNodes(hasText("4 cartes à donner.")).fetchSemanticsNodes().size)
    }

    @Test
    fun `finished game without rotation, seven players`() {
        show(base.copy(nextRound = null, cardsToPass = 3, suitOnesRemoved = true))
        assertEquals(1, composeRule.onAllNodes(hasText("3 cartes à donner, à gauche.")).fetchSemanticsNodes().size)
        assertShown("Cartes retirées", "Les quatre « 1 » des couleurs.")
    }

    @Test
    fun `the button of the game opens the reminder`() {
        val game = PapayooGameUiMapper.map(SampleGames.game(emptyList(), target = 400), SampleGames.players)
        composeRule.setContent {
            TableurPlusTheme {
                PapayooGameScreen(PapayooGameUiState(loading = false, game = game), PapayooGameActions())
            }
        }
        composeRule.onNodeWithContentDescription("Rappel des règles").performClick()
        assertShown("400 points. La partie s’arrête")
        composeRule.onNodeWithText("OK").assertIsDisplayed().performClick()
        assertEquals(0, count("La partie s’arrête"))
    }

    private companion object {
        const val VARIANTS = "Variantes"
        const val GRAND_SLAM = "Grand Chelem"
        const val PAYOO_ONE = "Payoo 1 bonus"
        const val BET = "Pari"
        const val ROTATION = "Écart tournant"
        const val EXACT_SCORE = "Score exact"
        const val REVENGE = "Vengeance"
    }
}
