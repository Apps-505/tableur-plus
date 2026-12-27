package com.leclaude.tableurplus

import com.leclaude.tableurplus.domain.settings.ThemeMode
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSettingsRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `the theme and the player icons follow what is stored`() {
        val settings = FakeSettingsRepository()
        val players = FakePlayerRepository(SampleGames.players)
        val viewModel = MainViewModel(settings, players)
        assertEquals(ThemeMode.SYSTEM, viewModel.themeMode.value)
        assertEquals(SampleGames.players.associate { it.name to it.icon }, viewModel.playerIcons.value)

        settings.theme.value = ThemeMode.DARK
        players.players.value = listOf(SampleGames.players.first().copy(icon = "owl"))
        assertEquals(ThemeMode.DARK, viewModel.themeMode.value)
        assertEquals(mapOf("Camille" to "owl"), viewModel.playerIcons.value)
    }
}
