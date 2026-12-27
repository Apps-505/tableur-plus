package com.leclaude.tableurplus.feature.backup

import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.domain.backup.BackupFileException
import com.leclaude.tableurplus.domain.backup.BackupFileStore
import com.leclaude.tableurplus.domain.backup.BackupRepository
import com.leclaude.tableurplus.domain.settings.SettingsRepository
import com.leclaude.tableurplus.ui.format.Dates

/** Fait les sauvegardes et note leur date. Une écriture impossible lève une [BackupFileException]. */
class BackupExporter(
    private val backupRepository: BackupRepository,
    private val settingsRepository: SettingsRepository,
    private val files: BackupFileStore,
    private val timeSource: TimeSource,
) {
    /** Voir [BackupFileStore.canAutoSave]. */
    val canAutoSave: Boolean get() = files.canAutoSave

    /** Écrit une sauvegarde dans [uri] ; [automatic] : fichier de la sauvegarde automatique. */
    suspend fun writeTo(uri: String, automatic: Boolean) {
        files.write(uri, backupRepository.export())
        settingsRepository.backupDone(timeSource.now(), automatic)
    }

    /** Prépare une copie à partager et renvoie son adresse. Partager compte comme une sauvegarde. */
    suspend fun share(): String {
        val uri = files.shareable(backupRepository.export(), suggestedFileName())
        settingsRepository.backupDone(timeSource.now(), automatic = false)
        return uri
    }

    /** Nom proposé pour un export. */
    fun suggestedFileName(): String = backupFileName(timeSource.now())
}

/** Nom proposé pour un export ou un partage fait à [now] : `tableur-plus-2026-12-21.json` (date locale). */
fun backupFileName(now: Long): String = "tableur-plus-${Dates.local(now).date}.json"
