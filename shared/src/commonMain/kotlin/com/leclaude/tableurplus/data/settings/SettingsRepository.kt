package com.leclaude.tableurplus.data.settings

import com.leclaude.tableurplus.data.db.AppSettingsEntity
import com.leclaude.tableurplus.data.db.SettingsDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Réglages de l'application. */
interface SettingsRepository {
    fun observeThemeMode(): Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)
}

class DefaultSettingsRepository(private val settingsDao: SettingsDao) : SettingsRepository {
    /** Une valeur inconnue (version plus récente) revient au choix par défaut. */
    override fun observeThemeMode(): Flow<ThemeMode> = settingsDao.observe().map { settings ->
        ThemeMode.entries.firstOrNull { it.name == settings?.themeMode } ?: ThemeMode.SYSTEM
    }

    override suspend fun setThemeMode(mode: ThemeMode) = settingsDao.save(AppSettingsEntity(themeMode = mode.name))
}
