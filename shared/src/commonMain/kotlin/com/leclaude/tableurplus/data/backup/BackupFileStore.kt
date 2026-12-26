package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.ui.format.Dates

/**
 * Fichiers de sauvegarde : documents choisis sur l'appareil, désignés par une adresse propre à la plateforme
 * (`content://` sur Android), et copie à partager. Une opération impossible lève une [BackupFileException].
 */
interface BackupFileStore {
    suspend fun write(uri: String, text: String)

    suspend fun read(uri: String): String

    /** Écrit une copie partageable et renvoie son adresse. */
    suspend fun shareable(text: String, name: String): String

    /** Nom du fichier, à afficher ; null s'il est inconnu. */
    suspend fun displayName(uri: String): String?
}

/** Fichier de sauvegarde inaccessible : autorisation retirée, fichier supprimé, stockage plein… */
class BackupFileException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Type des fichiers de sauvegarde. */
const val BACKUP_MIME_TYPE = "application/json"

/** Nom proposé pour la sauvegarde automatique, toujours réécrite dans le même fichier. */
const val AUTO_BACKUP_FILE_NAME = "tableur-plus.json"

/** Nom proposé pour un export ou un partage fait à [now] : `tableur-plus-2026-12-21.json` (date locale). */
fun backupFileName(now: Long): String = "tableur-plus-${Dates.local(now).date}.json"
