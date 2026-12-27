package com.leclaude.tableurplus.feature.settings

import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.AppInfo
import com.leclaude.tableurplus.domain.settings.ThemeMode
import com.leclaude.tableurplus.testing.FakeSettingsRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.assertReported
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `the chosen theme is stored and shown`() = runTest {
        val settings = FakeSettingsRepository()
        val viewModel = SettingsViewModel(settings, AppInfo("1.2.3", "Pixel 8"), ActionErrors())
        assertEquals("1.2.3", viewModel.appInfo.version)
        viewModel.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, settings.theme.value)
        assertEquals(ThemeMode.LIGHT, viewModel.themeMode.first { it != ThemeMode.SYSTEM })
    }

    @Test
    fun `a theme that cannot be saved is reported`() = runTest {
        val settings = FakeSettingsRepository().apply { failing = true }
        val errors = ActionErrors()
        SettingsViewModel(settings, AppInfo("1.2.3", "Pixel 8"), errors).setThemeMode(ThemeMode.DARK)
        errors.assertReported()
        assertEquals(ThemeMode.SYSTEM, settings.theme.value)
    }
}
