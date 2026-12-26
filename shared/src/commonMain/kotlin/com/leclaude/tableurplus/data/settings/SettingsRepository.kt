package com.leclaude.tableurplus.data.settings

import com.leclaude.tableurplus.data.db.SettingsDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Réglages de l'application. */
interface SettingsRepository {
    fun observeThemeMode(): Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)

    fun observeBackup(): Flow<BackupSettings>

    /** Choisit le fichier de la sauvegarde automatique ; rien n'y est encore écrit. */
    suspend fun setAutoBackupFile(uri: String)

    /** Une sauvegarde vient d'être faite ; [automatic] : dans le fichier automatique. */
    suspend fun backupDone(at: Long, automatic: Boolean)

    suspend fun snoozeBackupReminder(until: Long)

    suspend fun setRestoreOfferDone()
}

class DefaultSettingsRepository(private val settingsDao: SettingsDao) : SettingsRepository {
    /** Une valeur inconnue (version plus récente) revient au choix par défaut. */
    override fun observeThemeMode(): Flow<ThemeMode> = settingsDao.observe().map { settings ->
        ThemeMode.entries.firstOrNull { it.name == settings?.themeMode } ?: ThemeMode.SYSTEM
    }

    override suspend fun setThemeMode(mode: ThemeMode) = settingsDao.update { it.copy(themeMode = mode.name) }

    override fun observeBackup(): Flow<BackupSettings> = settingsDao.observe().map { settings ->
        settings?.run {
            BackupSettings(autoBackupUri, autoBackupAt, lastBackupAt, reminderSnoozedUntil, restoreOfferDone)
        } ?: BackupSettings()
    }

    override suspend fun setAutoBackupFile(uri: String) =
        settingsDao.update { it.copy(autoBackupUri = uri, autoBackupAt = null) }

    override suspend fun backupDone(at: Long, automatic: Boolean) = settingsDao.update {
        it.copy(lastBackupAt = at, autoBackupAt = if (automatic) at else it.autoBackupAt)
    }

    override suspend fun snoozeBackupReminder(until: Long) =
        settingsDao.update { it.copy(reminderSnoozedUntil = until) }

    override suspend fun setRestoreOfferDone() = settingsDao.update { it.copy(restoreOfferDone = true) }
}
