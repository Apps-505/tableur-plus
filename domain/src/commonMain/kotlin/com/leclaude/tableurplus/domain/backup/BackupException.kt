package com.leclaude.tableurplus.domain.backup

/** Raison du refus d'un fichier à importer. */
enum class BackupError { NOT_A_BACKUP, NEWER_VERSION, INVALID_CONTENT }

class BackupException(val error: BackupError, message: String, cause: Throwable? = null) : Exception(message, cause)
