package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.backup.BackupSettings
import com.leclaude.tableurplus.domain.settings.SettingsRepository
import com.leclaude.tableurplus.domain.settings.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Réglages gardés en mémoire. */
class FakeSettingsRepository(initial: BackupSettings = BackupSettings()) : SettingsRepository {
    val theme = MutableStateFlow(ThemeMode.SYSTEM)
    val backup = MutableStateFlow(initial)

    /** Fait échouer le changement de thème. */
    var failing = false

    override fun observeThemeMode(): Flow<ThemeMode> = theme

    override suspend fun setThemeMode(mode: ThemeMode) {
        check(!failing) { "Enregistrement refusé par le test" }
        theme.value = mode
    }

    override fun observeBackup(): Flow<BackupSettings> = backup

    override suspend fun setAutoBackupFile(uri: String) =
        backup.update { it.copy(autoBackupUri = uri, autoBackupAt = null) }

    override suspend fun backupDone(at: Long, automatic: Boolean) = backup.update {
        it.copy(lastBackupAt = at, autoBackupAt = if (automatic) at else it.autoBackupAt)
    }

    override suspend fun snoozeBackupReminder(until: Long) = backup.update { it.copy(reminderSnoozedUntil = until) }

    override suspend fun setRestoreOfferDone() = backup.update { it.copy(restoreOfferDone = true) }
}
