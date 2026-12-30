package com.leclaude.tableurplus.feature.skyjo.setup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

/** Chaque interrupteur ne change que sa variante. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class SkyjoVariantSwitchesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val all = SkyjoVariants(
        closingBonus = true,
        rescue = true,
        milestoneBonus = SkyjoVariants.DEFAULT_MILESTONE_BONUS,
        survival = true,
        rescueKit = true,
        identicalRow = true,
        straight = true,
        gambler = true,
        gamblerOnLastTurn = true,
        doubleDiscard = true,
        meFirst = true,
    )

    /** Pour chaque nom affiché, la variante de [from] recopiée dans des réglages. */
    private val switches: Map<String, SkyjoVariants.(from: SkyjoVariants) -> SkyjoVariants> = mapOf(
        "Coup double" to { copy(closingBonus = it.closingBonus) },
        "Sauvetage" to { copy(rescue = it.rescue) },
        "Paliers" to { copy(milestoneBonus = it.milestoneBonus) },
        "Survie" to { copy(survival = it.survival) },
        "Kit de secours" to { copy(rescueKit = it.rescueKit) },
        "Ligne" to { copy(identicalRow = it.identicalRow) },
        "Suite !" to { copy(straight = it.straight) },
        "Gambler" to { copy(gambler = it.gambler) },
        "Double défausse" to { copy(doubleDiscard = it.doubleDiscard) },
        "Moi d’abord" to { copy(meFirst = it.meFirst) },
    )

    /** L'option du dernier tour n'est affichée que si le Gambler est actif. */
    private val lastTurn: Map<String, SkyjoVariants.(from: SkyjoVariants) -> SkyjoVariants> =
        mapOf("Gambler autorisé au dernier tour" to { copy(gamblerOnLastTurn = it.gamblerOnLastTurn) })

    /** Part de [from] et touche chaque interrupteur, qui doit donner sa variante de [to] et rien d'autre. */
    private fun assertEachSwitchChangesItsVariant(from: SkyjoVariants, to: SkyjoVariants) {
        var chosen = from
        composeRule.setContent {
            TableurPlusTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SkyjoVariantsSection(SkyjoGameSettings(variants = from), onVariants = { chosen = it })
                }
            }
        }
        (if (from.gambler) switches + lastTurn else switches).forEach { (name, change) ->
            composeRule.onNodeWithText(name).performScrollTo().performClick()
            composeRule.waitForIdle()
            assertEquals(from.change(to), chosen, name)
        }
    }

    /** Une variante du catalogue ou un réglage sans interrupteur échoue ici. */
    @Test
    fun `every variant has its switch`() {
        assertEquals(SkyjoVariant.entries, SkyjoVariant.active(SkyjoGameSettings(variants = all)))
        assertEquals(
            all,
            (switches + lastTurn).values.fold(SkyjoVariants()) { variants, change -> variants.change(all) },
        )
    }

    @Test
    fun `each switch turns on its variant only`() = assertEachSwitchChangesItsVariant(SkyjoVariants(), all)

    @Test
    fun `each switch turns off its variant only`() = assertEachSwitchChangesItsVariant(all, SkyjoVariants())
}
