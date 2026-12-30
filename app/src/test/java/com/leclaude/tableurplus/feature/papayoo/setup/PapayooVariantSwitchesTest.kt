package com.leclaude.tableurplus.feature.papayoo.setup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariantChoice
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.ui.components.WrongFields
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Chaque interrupteur ne change que sa variante. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class PapayooVariantSwitchesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val all = PapayooVariants(
        grandSlam = true,
        payooOneBonus = true,
        bet = PapayooBetVariant(PapayooBetPenalty.Fixed()),
        passRotation = PapayooPassRotation.LeftRight(),
        exactScore = true,
        revenge = PapayooRevengeVariant(),
    )

    /** Pour chaque nom affiché, la variante de [from] recopiée dans des réglages. */
    private val switches: Map<String, PapayooVariants.(from: PapayooVariants) -> PapayooVariants> = mapOf(
        "Grand Chelem" to { copy(grandSlam = it.grandSlam) },
        "Payoo 1 bonus" to { copy(payooOneBonus = it.payooOneBonus) },
        "Pari" to { copy(bet = it.bet) },
        "Écart tournant" to { copy(passRotation = it.passRotation) },
        "Score exact" to { copy(exactScore = it.exactScore) },
        "Vengeance" to { copy(revenge = it.revenge) },
    )

    /** Part de [from] et touche chaque interrupteur, qui doit donner sa variante de [to] et rien d'autre. */
    private fun assertEachSwitchChangesItsVariant(from: PapayooVariants, to: PapayooVariants) {
        var chosen = from
        composeRule.setContent {
            TableurPlusTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PapayooVariantsSection(
                        choice = PapayooVariantChoice(enabled = true, variants = from),
                        playerCount = 4,
                        wrongPoints = WrongFields(),
                        onEnabled = {},
                        onVariants = { chosen = it },
                    )
                }
            }
        }
        switches.forEach { (name, change) ->
            composeRule.onNodeWithText(name).performScrollTo().performClick()
            composeRule.waitForIdle()
            assertEquals(from.change(to), chosen, name)
        }
    }

    /** Une variante du catalogue ou un réglage sans interrupteur échoue ici. */
    @Test
    fun `every variant has its switch`() {
        assertEquals(PapayooVariant.entries, PapayooVariant.active(all))
        assertEquals(all, switches.values.fold(PapayooVariants.NONE) { variants, change -> variants.change(all) })
    }

    @Test
    fun `each switch turns on its variant only`() = assertEachSwitchChangesItsVariant(PapayooVariants.NONE, all)

    @Test
    fun `each switch turns off its variant only`() = assertEachSwitchChangesItsVariant(all, PapayooVariants.NONE)
}
