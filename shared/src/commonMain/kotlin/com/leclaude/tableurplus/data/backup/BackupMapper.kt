package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.domain.backup.BackupError
import com.leclaude.tableurplus.domain.backup.BackupException
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.series.Series
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/** Écriture et lecture du fichier de sauvegarde. */
object BackupMapper {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(
        players: List<Player>,
        games: List<SavedGame>,
        exportedAt: Long,
        series: List<Series> = emptyList(),
        counters: List<CounterBackup> = emptyList(),
    ): String = json.encodeToString(
        BackupFile.serializer(),
        games.fold(
            BackupFile(
                exportedAt = exportedAt,
                players = players.map { BackupPlayer(it.id.value, it.name, it.icon) },
                series = series.map { BackupSeries(it.game.type.code, it.name, it.gameIds.sorted(), it.game.counter) },
                counters = counters,
            ),
            ::add,
        ),
    )

    private fun add(file: BackupFile, saved: SavedGame): BackupFile = when (saved) {
        is SavedGame.Papayoo -> file.copy(papayoo = file.papayoo + PapayooBackupMapper.toBackup(saved.game))
        is SavedGame.Skyjo -> file.copy(skyjo = file.skyjo + SkyjoBackupMapper.toBackup(saved.game))
        is SavedGame.Counter -> file.copy(counterGames = file.counterGames + CounterBackupMapper.toBackup(saved.game))
        is SavedGame.SkullKing -> file.copy(skullKing = file.skullKing + SkullKingBackupMapper.toBackup(saved.game))
    }

    /**
     * Les parties de tous les jeux du fichier. [player] : joueur d'après son identifiant dans le fichier ; [counters] :
     * compteur de chaque identifiant du fichier.
     */
    fun games(
        file: BackupFile,
        counters: Map<Long, Counter> = counters(file),
        player: (Long) -> PlayerId,
    ): List<SavedGame> = GameType.entries.flatMap { gamesOf(it, file, counters, player) }

    /** Compteurs du fichier, par identifiant. */
    fun counters(file: BackupFile): Map<Long, Counter> =
        file.counters.associate { it.id to CounterBackupMapper.toDomain(it) }

    /** Sans `else` : un jeu oublié ne compile pas. */
    private fun gamesOf(
        type: GameType,
        file: BackupFile,
        counters: Map<Long, Counter>,
        player: (Long) -> PlayerId,
    ): List<SavedGame> = when (type) {
        GameType.PAPAYOO -> file.papayoo.map { SavedGame.Papayoo(PapayooBackupMapper.toDomain(it, player)) }

        GameType.SKYJO -> file.skyjo.map { SavedGame.Skyjo(SkyjoBackupMapper.toDomain(it, player)) }

        GameType.COUNTER ->
            file.counterGames.map { SavedGame.Counter(CounterBackupMapper.toDomain(it, counters, player)) }

        GameType.SKULL_KING ->
            file.skullKing.map { SavedGame.SkullKing(SkullKingBackupMapper.toDomain(it, player)) }
    }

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
        requireDistinct(file.counters.map { it.id }) { "Identifiants de compteurs en double" }
        requireDistinct(file.counters.map { PlayerNames.key(it.name) }) { "Noms de compteurs en double" }
        val known = file.players.associate { it.id to PlayerId(it.id) }
        val games = games(file) { id -> requireNotNull(known[id]) { "Joueur $id inconnu" } }
        requireDistinct(games.map { it.id }) { "Identifiants de parties en double" }
        checkSeries(file, games)
    }

    private fun checkSeries(file: BackupFile, games: List<SavedGame>) {
        requireDistinct(file.series.map { Triple(it.type, it.counter, PlayerNames.key(it.name)) }) {
            "Noms de séries en double"
        }
        file.series.forEach { series ->
            val type = requireNotNull(GameType.fromCode(series.type)) { "Jeu ${series.type} inconnu" }
            val known = games.filter { it.played == PlayedGame(type, series.counter) }.map { it.id }
            require(PlayerNames.clean(series.name).isNotEmpty()) { "Nom de série vide" }
            require(known.containsAll(series.games)) { "Série « ${series.name} » : partie inconnue" }
        }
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
