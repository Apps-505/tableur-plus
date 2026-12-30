package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.data.backup.BackupMapper
import com.leclaude.tableurplus.domain.backup.BackupFileException
import com.leclaude.tableurplus.domain.backup.BackupFileStore
import com.leclaude.tableurplus.domain.backup.BackupRepository
import com.leclaude.tableurplus.domain.backup.CheckedBackup
import com.leclaude.tableurplus.domain.backup.ImportMode
import com.leclaude.tableurplus.domain.backup.ImportResult
import com.leclaude.tableurplus.domain.model.PlayerId

/** Exporte toujours [FakeBackupRepository.EXPORT] et note les imports. [data] : l'application contient des données. */
class FakeBackupRepository(private val data: Boolean = true) : BackupRepository {
    val imports = mutableListOf<Pair<CheckedBackup, ImportMode>>()

    override suspend fun export(): String = EXPORT

    override suspend fun hasData(): Boolean = data

    override fun check(text: String): CheckedBackup {
        val file = BackupMapper.decode(text)
        return CheckedBackup(text, gameCount = BackupMapper.games(file, player = ::PlayerId).size)
    }

    override suspend fun import(backup: CheckedBackup, mode: ImportMode): ImportResult {
        imports += backup to mode
        return ImportResult(gamesAdded = backup.gameCount, gamesSkipped = 0, playersAdded = 0)
    }

    companion object {
        const val EXPORT = "{export}"
    }
}

/** Fichiers en mémoire ; une adresse de [refused] ne peut pas être écrite. */
class FakeBackupFileStore(
    private val content: Map<String, String> = emptyMap(),
    override val canAutoSave: Boolean = true,
) : BackupFileStore {
    val written = mutableListOf<Pair<String, String>>()
    val refused = mutableSetOf<String>()

    /** Adresses dont l'autorisation d'écrire est à redemander. */
    val locked = mutableSetOf<String>()

    override suspend fun write(uri: String, text: String) {
        if (uri in refused) throw BackupFileException("refusé")
        if (uri in locked) throw BackupFileException("à autoriser", permissionNeeded = true)
        written += uri to text
    }

    override suspend fun read(uri: String): String = content[uri] ?: throw BackupFileException("absent")

    override suspend fun shareable(text: String, name: String) = "content://share/$name"

    override suspend fun displayName(uri: String): String = "$uri.json"
}
