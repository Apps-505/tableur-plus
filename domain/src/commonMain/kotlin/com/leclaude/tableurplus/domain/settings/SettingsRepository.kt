package com.leclaude.tableurplus.domain.settings

import com.leclaude.tableurplus.domain.backup.BackupSettings
import kotlinx.coroutines.flow.Flow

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
