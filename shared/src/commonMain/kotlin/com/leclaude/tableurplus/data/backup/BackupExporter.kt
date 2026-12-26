package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.settings.SettingsRepository

/** Fait les sauvegardes et note leur date. Une écriture impossible lève une [BackupFileException]. */
class BackupExporter(
    private val backupRepository: BackupRepository,
    private val settingsRepository: SettingsRepository,
    private val files: BackupFileStore,
    private val timeSource: TimeSource,
) {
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
