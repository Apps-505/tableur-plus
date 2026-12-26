package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlin.collections.List

/** Raison du refus d'un fichier à importer. */
enum class BackupError { NOT_A_BACKUP, NEWER_VERSION, INVALID_CONTENT }

class BackupException(val error: BackupError, message: String, cause: Throwable? = null) : Exception(message, cause)

/** Écriture et lecture du fichier de sauvegarde. */
object BackupMapper {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(
        players: List<Player>,
        papayoo: List<PapayooSavedGame>,
        skyjo: List<SkyjoSavedGame>,
        exportedAt: Long,
    ): String = json.encodeToString(
        BackupFile.serializer(),
        BackupFile(
            exportedAt = exportedAt,
            players = players.map { BackupPlayer(it.id.value, it.name, it.icon) },
            papayoo = papayoo.map(PapayooBackupMapper::toBackup),
            skyjo = skyjo.map(SkyjoBackupMapper::toBackup),
        ),
    )

    /** Lit un fichier et vérifie tout son contenu ; lève une [BackupException] s'il ne peut pas être importé. */
    fun decode(text: String): BackupFile {
        val header = guard(BackupError.NOT_A_BACKUP) { json.decodeFromString(BackupHeader.serializer(), text) }
        if (header.format != BackupFile.FORMAT) {
            throw BackupException(BackupError.NOT_A_BACKUP, "Format ${header.format}")
        }
        if (header.version > BackupFile.CURRENT_VERSION) {
            throw BackupException(BackupError.NEWER_VERSION, "Version ${header.version}")
        }
        return guard(BackupError.INVALID_CONTENT) {
            json.decodeFromString(BackupFile.serializer(), text).also(::check)
        }
    }

    private fun check(file: BackupFile) {
        require(file.players.none { PlayerNames.clean(it.name).isEmpty() }) { "Nom de joueur vide" }
        requireDistinct(file.players.map { PlayerNames.key(it.name) }) { "Noms de joueurs en double" }
        requireDistinct(file.players.map { it.id }) { "Identifiants de joueurs en double" }
        requireDistinct(file.papayoo.map { it.id } + file.skyjo.map { it.id }) { "Identifiants de parties en double" }
        val known = file.players.associate { it.id to PlayerId(it.id) }
        val player = { id: Long -> requireNotNull(known[id]) { "Joueur $id inconnu" } }
        file.papayoo.forEach { PapayooBackupMapper.toDomain(it, player) }
        file.skyjo.forEach { SkyjoBackupMapper.toDomain(it, player) }
    }

    /** Convertit les erreurs de lecture ou de contrôle en [BackupException]. */
    private fun <T> guard(error: BackupError, block: () -> T): T = try {
        block()
    } catch (e: IllegalArgumentException) {
        // Comprend les erreurs de lecture JSON (SerializationException).
        throw BackupException(error, e.message.orEmpty(), e)
    } catch (e: IllegalStateException) {
        throw BackupException(error, e.message.orEmpty(), e)
    }
}

internal fun requireDistinct(values: List<Any>, message: () -> String) =
    require(values.toSet().size == values.size, message)
