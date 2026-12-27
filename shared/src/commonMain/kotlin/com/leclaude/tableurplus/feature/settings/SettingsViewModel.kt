package com.leclaude.tableurplus.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.AppInfo
import com.leclaude.tableurplus.core.launchAction
import com.leclaude.tableurplus.domain.settings.SettingsRepository
import com.leclaude.tableurplus.domain.settings.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Réglages de l'appli, hors sauvegarde : le thème. */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    appInfo: AppInfo,
    private val errors: ActionErrors,
) : ViewModel() {

    val version: String = appInfo.version

    val themeMode: StateFlow<ThemeMode> = settingsRepository.observeThemeMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ThemeMode.SYSTEM)

    fun setThemeMode(mode: ThemeMode) {
        launchAction(errors) { settingsRepository.setThemeMode(mode) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
