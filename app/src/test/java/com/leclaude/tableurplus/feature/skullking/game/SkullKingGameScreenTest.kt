package com.leclaude.tableurplus.feature.skullking.game

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.feature.game.FinishedGameActions
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h2000dp-xhdpi")
class SkullKingGameScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val done = mutableListOf<String>()

    private fun show(game: SkullKingSavedGame) = composeRule.setContent {
        val state = SkullKingGameUiState(loading = false, SkullKingGameUiMapper.map(game, SampleGames.players))
        val actions = SkullKingGameActions(
            onEnterRound = { done += "next" },
            onCorrectLastRound = { done += "correct" },
            onFinish = { done += "finish" },
            finished = FinishedGameActions(onResume = { done += "resume" }),
        )
        TableurPlusTheme { SkullKingGameScreen(PlayableGame.COUNTER, state, actions) }
    }

    private fun tap(text: String) = composeRule.onNodeWithText(text).performScrollTo().performClick()

    @Test
    fun `a game in progress can go on, be corrected or stopped`() {
        show(SkullKingSampleGames.game(SkullKingSampleGames.fiveRounds))
        composeRule.onNodeWithText("6 cartes · Julie distribue, Camille commence").assertExists()
        composeRule.onNodeWithContentDescription("Modifier la partie").assertDoesNotExist()
        tap("Lancer la manche 6")
        tap("M5")
        tap("Terminer la partie")
        composeRule.onNodeWithText("Terminer").performClick()
        assertEquals(listOf("next", "correct", "finish"), done)
    }

    @Test
    fun `a shared victory offers a tie-break instead of going on`() {
        show(
            SkullKingSampleGames.game(SkullKingSampleGames.tenRounds)
                .copy(finish = SkullKingFinishState(at = 2, manual = false)),
        )
        composeRule.onNodeWithText("Reprendre").assertDoesNotExist()
        tap("Jouer une manche de départage")
        assertEquals(listOf("resume"), done)
    }

    @Test
    fun `a game stopped by hand is simply resumed`() {
        show(
            SkullKingSampleGames.game(SkullKingSampleGames.fiveRounds)
                .copy(finish = SkullKingFinishState(at = 2, manual = true)),
        )
        composeRule.onNodeWithText("Jouer une manche de départage").assertDoesNotExist()
        tap("Reprendre")
        assertEquals(listOf("resume"), done)
    }

    @Test
    fun `the rules only tell what applies to the game`() {
        show(SkullKingSampleGames.game(variants = SkullKingVariants(keptBonus = true), playerCount = 2))
        composeRule.onNodeWithContentDescription("Rappel des règles").performClick()
        composeRule.onNodeWithText("Fantôme").assertExists()
        composeRule.onNodeWithText("Bonus même si la mise est ratée").assertExists()
        composeRule.onNodeWithText("Seulement si la mise est réussie", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Kraken").assertDoesNotExist()
        composeRule.onNodeWithText("au plus", substring = true).assertDoesNotExist()
    }
}
