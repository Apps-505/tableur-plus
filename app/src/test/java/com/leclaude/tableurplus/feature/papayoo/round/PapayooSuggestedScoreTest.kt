package com.leclaude.tableurplus.feature.papayoo.round

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.testing.SampleGames
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Dernier score : proposé, jamais compté sans un appui. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h1100dp-xhdpi")
class PapayooSuggestedScoreTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ids = SampleGames.ids
    private var form by mutableStateOf(
        PapayooRoundEntryForm(totals = ids.take(4).zip(listOf("15", "52", "6", "169")).toMap()),
    )

    private fun entry() = PapayooRoundEntryUi(
        roundNumber = 1,
        editing = false,
        seats = SampleGames.players.mapIndexed { index, player -> PapayooSeatUi(player.id, player.name, index) },
        variants = PapayooVariants.NONE,
        papayooSuit = PapayooSuit.HEARTS,
        form = form,
        evaluation = PapayooRoundEntryLogic.evaluate(form, ids, PapayooVariants.NONE, PapayooSuit.HEARTS, emptyMap()),
    )

    @Test
    fun `the last score waits for the check mark`() {
        composeRule.setContent {
            PapayooRoundEntryScreen(
                PapayooRoundEntryUiState(loading = false, entry = entry()),
                PapayooRoundEntryActions(
                    onTotal = { id, text -> form = form.copy(totals = form.totals + (id to text)) },
                ),
            )
        }
        composeRule.onNodeWithText("Score à valider").assertIsDisplayed()
        composeRule.onNodeWithText("Valider la manche").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Léa : mettre 8").performClick()
        composeRule.onNodeWithText("Score à valider").assertDoesNotExist()
        assertEquals("8", form.totals[ids[4]])
    }
}
