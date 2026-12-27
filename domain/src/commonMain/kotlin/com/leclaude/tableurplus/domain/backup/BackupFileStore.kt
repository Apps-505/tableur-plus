package com.leclaude.tableurplus.domain.backup

/**
 * Fichiers de sauvegarde : documents choisis sur l'appareil, désignés par une adresse propre à la plateforme
 * (`content://` sur Android), et copie à partager. Une opération impossible lève une [BackupFileException].
 */
interface BackupFileStore {
    /** Un fichier choisi une fois peut être réécrit à chaque fin de partie ; faux dans Safari et Firefox. */
    val canAutoSave: Boolean get() = true

    suspend fun write(uri: String, text: String)

    suspend fun read(uri: String): String

    /** Écrit une copie partageable et renvoie son adresse. */
    suspend fun shareable(text: String, name: String): String

    /** Nom du fichier, à afficher ; null s'il est inconnu. */
    suspend fun displayName(uri: String): String?
}

/**
 * Fichier de sauvegarde inaccessible : autorisation retirée, fichier supprimé, stockage plein…
 * [permissionNeeded] : il suffit de redemander l'autorisation d'écrire (version web, après une réouverture).
 */
class BackupFileException(message: String, cause: Throwable? = null, val permissionNeeded: Boolean = false) :
    Exception(message, cause)

/** Type des fichiers de sauvegarde. */
const val BACKUP_MIME_TYPE = "application/json"

/** Nom proposé pour la sauvegarde automatique, toujours réécrite dans le même fichier. */
const val AUTO_BACKUP_FILE_NAME = "tableur-plus.json"
