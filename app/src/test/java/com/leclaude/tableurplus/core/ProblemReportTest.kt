package com.leclaude.tableurplus.core

import org.junit.Test
import java.io.File
import java.net.URI
import java.net.URLDecoder
import kotlin.test.assertContains
import kotlin.test.assertEquals

class ProblemReportTest {

    private fun parameters(uri: String) = URI(uri).rawQuery.split("&").associate {
        it.substringBefore("=") to URLDecoder.decode(it.substringAfter("="), "UTF-8")
    }

    @Test
    fun `the e-mail is filled in, special characters included`() {
        assertEquals(
            "mailto:apps505@proton.me?subject=Bug%20%26%20co&body=O%C3%B9%20%3F%0D%0AIci",
            ProblemReport.emailUri("Bug & co", "Où ?\nIci"),
        )
    }

    /** Un champ renommé dans le formulaire ne serait plus rempli, sans erreur visible. */
    @Test
    fun `every filled field exists in the GitHub form`() {
        val parameters = parameters(ProblemReport.issueUri(AppInfo("1.2.3", "Google Pixel 8, Android 15")))
        assertEquals("1.2.3", parameters["version"])
        assertEquals("Google Pixel 8, Android 15", parameters["device"])
        val form = File("../.github/ISSUE_TEMPLATE", parameters.getValue("template")).readText()
        (parameters.keys - "template").forEach { assertContains(form, "id: $it\n") }
    }
}
