package com.leclaude.tableurplus.feature.skyjo.game

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariant
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Repère « Variantes » du rappel : seulement s'il y a une variante active. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class SkyjoRulesDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun show(variants: SkyjoVariants) = composeRule.setContent {
        val settings = SkyjoGameSettings(variants = variants)
        TableurPlusTheme { SkyjoRulesDialog(settings, SkyjoVariant.active(settings), onDismiss = {}) }
    }

    /** Titres affichés, parmi une règle de base, le repère et deux variantes. */
    private fun shown() = listOf("Fermeture", "Variantes", "Double défausse", "Moi d’abord")
        .filter { composeRule.onAllNodes(hasText(it)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun `without variant, only the base rules`() {
        show(SkyjoVariants())
        assertEquals(listOf("Fermeture"), shown())
    }

    @Test
    fun `an active variant comes with the mark, an inactive one is not shown`() {
        show(SkyjoVariants(doubleDiscard = true))
        assertEquals(listOf("Fermeture", "Variantes", "Double défausse"), shown())
    }
}
