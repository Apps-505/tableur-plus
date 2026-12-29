package com.leclaude.tableurplus.feature.skyjo.game

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.SkyjoGames.round
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** « Moi d'abord » est sans effet à deux joueurs : ni l'écran de la partie ni le rappel des règles n'en parlent. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class SkyjoMeFirstTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun count(text: String) = composeRule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().size

    private fun assertRecalled(expected: Boolean, players: Int, vararg rounds: SkyjoRoundInput) {
        val settings = SkyjoGameSettings(variants = SkyjoVariants(meFirst = true, survival = true))
        val game = SkyjoGameUiMapper.map(
            SkyjoGames.game(settings, *rounds, playerCount = players),
            SampleGames.players,
        )
        composeRule.setContent {
            TableurPlusTheme { SkyjoGameScreen(SkyjoGameUiState(loading = false, game = game), SkyjoGameActions()) }
        }
        val shown = if (expected) 1 else 0
        assertEquals(shown, count("pierre-feuille-ciseaux"), "Écran de la partie")
        composeRule.onAllNodes(hasContentDescription("règles", substring = true, ignoreCase = true)).onFirst()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(1, count("Survie"), "Rappel des règles ouvert")
        assertEquals(shown, count("Moi d’abord"), "Rappel des règles")
    }

    @Test
    fun `recalled with three players`() = assertRecalled(expected = true, players = 3)

    @Test
    fun `not recalled with two players`() = assertRecalled(expected = false, players = 2)

    @Test
    fun `not recalled when only two players are left`() =
        assertRecalled(expected = false, players = 3, round(10, 101, 20))
}
