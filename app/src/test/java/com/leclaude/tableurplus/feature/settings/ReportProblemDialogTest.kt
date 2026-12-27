package com.leclaude.tableurplus.feature.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.core.AppInfo
import com.leclaude.tableurplus.core.ProblemReport
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class ReportProblemDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var closed = 0

    private fun open(onOpen: (String) -> Unit) {
        val handler = object : UriHandler {
            override fun openUri(uri: String) = onOpen(uri)
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                ReportProblemDialog(AppInfo("1.2.3", "Pixel 8"), onDismiss = { closed++ })
            }
        }
    }

    private fun tap(text: String) = composeRule.onNodeWithText(text).performClick()

    @Test
    fun `a problem is reported by e-mail or on GitHub`() {
        val opened = mutableListOf<String>()
        open { opened += it }
        tap("Par e-mail")
        tap("Sur GitHub")
        assertTrue(opened.first().startsWith("mailto:${ProblemReport.EMAIL}?subject=Tableur%20Plus%201.2.3"))
        assertTrue(opened.first().endsWith("Pixel%208"))
        assertEquals(ProblemReport.issueUri(AppInfo("1.2.3", "Pixel 8")), opened.last())
        assertEquals(2, closed)
    }

    @Test
    fun `without an e-mail app the address is shown`() {
        open { throw IllegalArgumentException("Aucune application") }
        tap("Par e-mail")
        composeRule.onNodeWithText(ProblemReport.EMAIL, substring = true).assertIsDisplayed()
        assertEquals(0, closed)
    }
}
