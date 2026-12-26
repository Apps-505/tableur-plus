package com.leclaude.tableurplus.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.feature.home.WelcomeScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class WelcomeScreenshotTest : ScreenshotTest() {
    @Test
    fun welcome() = capture("welcome") { WelcomeScreen() }

    @Test
    fun welcomeDark() = capture("welcome_dark", darkTheme = true) { WelcomeScreen() }
}
