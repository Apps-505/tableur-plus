package com.leclaude.tableurplus.feature.papayoo.editgame

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooTarget
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooTargetSection
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Cible d'une partie en cours : mêmes choix que « Nouvelle partie », sans cible déjà atteinte. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class PapayooEditTargetTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var target by mutableStateOf(350)

    @Test
    fun `the usual targets are offered and one already reached is explained`() {
        composeRule.setContent { PapayooTargetSection(target, onTarget = { target = it }, minimum = 301) }
        composeRule.onNodeWithText("350").assertIsSelected()
        composeRule.onNodeWithText("500").performClick()
        assertEquals(500, target)
        composeRule.onNodeWithText("Au moins 301", substring = true).assertExists()
    }

    @Test
    fun `another target must be above every score`() {
        assertNull(PapayooTarget.parse("300", minimum = 301))
        assertEquals(301, PapayooTarget.parse("301", minimum = 301))
        assertNull(PapayooTarget.parse("10000", minimum = 301))
    }
}
