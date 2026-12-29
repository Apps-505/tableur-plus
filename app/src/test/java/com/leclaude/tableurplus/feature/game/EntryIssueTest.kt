package com.leclaude.tableurplus.feature.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRules
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryActions
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryForm
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryLogic
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryScreen
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryUi
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryUiState
import com.leclaude.tableurplus.feature.papayoo.round.PapayooSeatUi
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryActions
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryForm
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryLogic
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryScreen
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryUi
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryUiState
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoSeatUi
import com.leclaude.tableurplus.testing.SampleGames
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Manche incomplète ou fausse : le message au-dessus du bouton dit précisément quoi corriger, dans les deux jeux. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class EntryIssueTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val players = SampleGames.players.take(3)
    private val ids = players.map { it.id }
    private var scores by mutableStateOf(emptyList<String>())
    private var chosen by mutableStateOf(false)
    private var bothCards by mutableStateOf(false)

    private fun shown(text: String) {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Valider la manche"))
        composeRule.onNodeWithText(text).assertExists()
    }

    private fun hidden(text: String) = composeRule.onNodeWithText(text, substring = true).assertDoesNotExist()

    @Test
    fun `skyjo names the players without a score, then the impossible ones`() {
        composeRule.setContent {
            val form = SkyjoRoundEntryForm(ids.zip(scores).toMap(), ids[0].takeIf { chosen })
            val rules = SkyjoRoundRules(1, ids, SkyjoGameMode.CLASSIC.settings)
            SkyjoRoundEntryScreen(
                SkyjoRoundEntryUiState(
                    loading = false,
                    entry = SkyjoRoundEntryUi(
                        roundNumber = 1,
                        correcting = false,
                        seats = players.mapIndexed { index, player -> SkyjoSeatUi(player.id, player.name, index) },
                        form = form,
                        evaluation = SkyjoRoundEntryLogic.evaluate(form, rules, ids.associateWith { 0 }),
                    ),
                ),
                SkyjoRoundEntryActions(),
            )
        }
        shown("Il manque qui a fermé.")
        shown("Il manque le score de ${players[0].name}, ${players[1].name} et ${players[2].name}.")
        scores = listOf("5", "150")
        chosen = true
        shown("Il manque le score de ${players[2].name}.")
        shown("Le score de ${players[1].name} doit être entre −17 et 142.")
        hidden("Il manque qui a fermé")
        scores = listOf("5", "15", "7")
        composeRule.waitForIdle()
        hidden("Il manque")
        hidden("doit être entre")
    }

    @Test
    fun `papayoo names the players without points, then what else is missing`() {
        val variants = PapayooVariants(payooOneBonus = true)
        composeRule.setContent {
            val form = PapayooRoundEntryForm(
                totals = ids.zip(scores).toMap(),
                papayooHolder = ids[0].takeIf { bothCards },
                payooOneHolder = ids[0].takeIf { chosen },
            )
            PapayooRoundEntryScreen(
                PapayooRoundEntryUiState(
                    loading = false,
                    entry = PapayooRoundEntryUi(
                        roundNumber = 1,
                        editing = false,
                        seats = players.mapIndexed { index, player -> PapayooSeatUi(player.id, player.name, index) },
                        variants = variants,
                        papayooSuit = null,
                        form = form,
                        evaluation = PapayooRoundEntryLogic.evaluate(form, ids, variants, null, emptyMap()),
                    ),
                ),
                PapayooRoundEntryActions(),
            )
        }
        shown("Il manque les points de ${players[0].name}, ${players[1].name} et ${players[2].name}.")
        scores = listOf("50", "100")
        shown("Il manque les points de ${players[2].name}.")
        scores = listOf("50", "100", "100")
        shown("Il manque le joueur qui a ramassé le Payoo 1.")
        hidden("Il manque les points")
        chosen = true
        composeRule.waitForIdle()
        hidden("Il manque")
        bothCards = true
        scores = listOf("40", "100", "110")
        shown("${players[0].name} doit avoir au moins 41 points pour ces deux cartes.")
    }
}
