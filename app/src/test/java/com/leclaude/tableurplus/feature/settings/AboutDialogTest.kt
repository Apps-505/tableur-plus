package com.leclaude.tableurplus.feature.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class AboutDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun open(onOpen: (String) -> Unit) {
        val handler = object : UriHandler {
            override fun openUri(uri: String) = onOpen(uri)
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                AboutDialog("1.2.3", onDismiss = {})
            }
        }
    }

    @Test
    fun `the privacy policy opens in the browser`() {
        val opened = mutableListOf<String>()
        open { opened += it }
        composeRule.onNodeWithText("Confidentialité").performClick()
        assertEquals(listOf(PRIVACY_URL), opened)
    }

    @Test
    fun `without a browser the dialog stays open`() {
        open { throw IllegalArgumentException("Aucune application") }
        composeRule.onNodeWithText("Confidentialité").performClick()
        composeRule.onNodeWithText("Confidentialité").assertIsDisplayed()
    }
}
