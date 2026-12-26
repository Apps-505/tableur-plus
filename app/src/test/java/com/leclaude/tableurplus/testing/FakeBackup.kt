package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.data.backup.BackupFile
import com.leclaude.tableurplus.data.backup.BackupFileException
import com.leclaude.tableurplus.data.backup.BackupFileStore
import com.leclaude.tableurplus.data.backup.BackupRepository
import com.leclaude.tableurplus.data.backup.ImportMode
import com.leclaude.tableurplus.data.backup.ImportResult

/** Exporte toujours [FakeBackupRepository.EXPORT] et note les imports. [data] : l'application contient des données. */
class FakeBackupRepository(private val data: Boolean = true) : BackupRepository {
    val imports = mutableListOf<Pair<BackupFile, ImportMode>>()

    override suspend fun export(): String = EXPORT

    override suspend fun hasData(): Boolean = data

    override suspend fun import(file: BackupFile, mode: ImportMode): ImportResult {
        imports += file to mode
        return ImportResult(gamesAdded = file.skyjo.size, gamesSkipped = 0, playersAdded = 0)
    }

    companion object {
        const val EXPORT = "{export}"
    }
}

/** Fichiers en mémoire ; une adresse de [refused] ne peut pas être écrite. */
class FakeBackupFileStore(private val content: Map<String, String> = emptyMap()) : BackupFileStore {
    val written = mutableListOf<Pair<String, String>>()
    val refused = mutableSetOf<String>()

    override suspend fun write(uri: String, text: String) {
        if (uri in refused) throw BackupFileException("refusé")
        written += uri to text
    }

    override suspend fun read(uri: String): String = content[uri] ?: throw BackupFileException("absent")

    override suspend fun shareable(text: String, name: String) = "content://share/$name"

    override suspend fun displayName(uri: String): String = "$uri.json"
}
