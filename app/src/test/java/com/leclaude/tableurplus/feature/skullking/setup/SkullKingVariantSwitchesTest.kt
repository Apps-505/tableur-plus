package com.leclaude.tableurplus.feature.skullking.setup

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Chaque interrupteur ne change que sa variante. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class SkullKingVariantSwitchesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val none = SkullKingVariants()
    private val all = SkullKingSampleGames.allVariants

    /** Pour chaque nom affiché, la variante de [from] recopiée dans des réglages. */
    private val switches: Map<String, SkullKingVariants.(from: SkullKingVariants) -> SkullKingVariants> = mapOf(
        "Bonus même si la mise est ratée" to { copy(keptBonus = it.keptBonus) },
        "Kraken" to { copy(kraken = it.kraken) },
        "Baleine blanche" to { copy(whiteWhale = it.whiteWhale) },
        "Butin" to { copy(loot = it.loot) },
    )

    /** Part de [from] et touche chaque interrupteur, qui doit donner sa variante de [to] et rien d'autre. */
    private fun assertEachSwitchChangesItsVariant(from: SkullKingVariants, to: SkullKingVariants, players: Int = 3) {
        var chosen = from
        composeRule.setContent {
            TableurPlusTheme { SkullKingVariantsSection(from, players, onVariants = { chosen = it }) }
        }
        switches.forEach { (name, change) ->
            composeRule.onNodeWithText(name).performClick()
            composeRule.waitForIdle()
            assertEquals(from.change(to), chosen, name)
        }
    }

    /** Une variante du catalogue ou un réglage sans interrupteur échoue ici. */
    @Test
    fun `every variant has its switch`() {
        assertEquals(SkullKingVariant.entries, SkullKingVariant.active(all))
        assertEquals(all, switches.values.fold(none) { variants, change -> variants.change(all) })
    }

    @Test
    fun `each switch turns on its variant only`() = assertEachSwitchChangesItsVariant(none, all)

    @Test
    fun `each switch turns off its variant only`() = assertEachSwitchChangesItsVariant(all, none)

    @Test
    fun `every variant can be chosen before the players`() = assertEachSwitchChangesItsVariant(none, all, players = 0)

    @Test
    fun `the loot cannot be chosen with two players`() {
        composeRule.setContent { TableurPlusTheme { SkullKingVariantsSection(all, 2, onVariants = {}) } }
        composeRule.onNodeWithText("Butin").assertIsNotEnabled().assertIsOff()
        composeRule.onNodeWithText("Pas à 2 joueurs", substring = true).assertExists()
    }
}
