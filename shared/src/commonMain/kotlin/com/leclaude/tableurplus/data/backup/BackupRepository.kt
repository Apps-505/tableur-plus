package com.leclaude.tableurplus.data.backup

import androidx.compose.runtime.key
import androidx.room3.withWriteTransaction
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.db.PlayerEntity
import com.leclaude.tableurplus.data.db.SeriesEntity
import com.leclaude.tableurplus.data.db.SeriesGameEntity
import com.leclaude.tableurplus.data.db.SeriesWithGames
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.db.papayoo.PapayooGameWriter
import com.leclaude.tableurplus.data.db.papayoo.PapayooMapper
import com.leclaude.tableurplus.data.db.skyjo.SkyjoGameWriter
import com.leclaude.tableurplus.data.db.skyjo.SkyjoMapper
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import kotlinx.coroutines.flow.map

/** Fusionner : ajouter ce qui manque. Remplacer : effacer les données actuelles, puis importer. */
enum class ImportMode { MERGE, REPLACE }

/** Bilan d'un import : parties ajoutées, parties déjà présentes (ignorées), joueurs créés. */
data class ImportResult(val gamesAdded: Int, val gamesSkipped: Int, val playersAdded: Int)

/** Export et import de toutes les données (joueurs et parties de tous les jeux). */
interface BackupRepository {
    /** Texte du fichier de sauvegarde. */
    suspend fun export(): String

    /** Vrai si l'application contient au moins un joueur ou une partie. */
    suspend fun hasData(): Boolean

    /**
     * Importe un fichier déjà vérifié ([BackupMapper.decode]), en une transaction.
     *
     * Les joueurs sont rapprochés par leur nom, comme à l'ajout ; les autres sont créés. En fusion, une partie déjà
     * présente (même jeu, même date de création, mêmes joueurs aux mêmes places) est ignorée.
     */
    suspend fun import(file: BackupFile, mode: ImportMode): ImportResult
}

class DefaultBackupRepository(private val database: TableurPlusDatabase, private val timeSource: TimeSource) :
    BackupRepository {
    private val playerDao = database.playerDao()
    private val gameDao = database.gameDao()
    private val seriesDao = database.seriesDao()
    private val papayooWriter = PapayooGameWriter(database)
    private val skyjoWriter = SkyjoGameWriter(database)

    override suspend fun export(): String = database.withWriteTransaction {
        BackupMapper.encode(
            players = playerDao.getAll().map { Player(PlayerId(it.id), it.name, it.icon) },
            papayoo = database.papayooDao().getAll().map(PapayooMapper::toDomain),
            skyjo = database.skyjoDao().getAll().map(SkyjoMapper::toDomain),
            series = seriesDao.getAll().mapNotNull(SeriesWithGames::toDomain),
            exportedAt = timeSource.now(),
        )
    }

    // Une partie a toujours des joueurs : il suffit de regarder les joueurs.
    override suspend fun hasData(): Boolean = playerDao.getAll().isNotEmpty()

    override suspend fun import(file: BackupFile, mode: ImportMode): ImportResult = database.withWriteTransaction {
        if (mode == ImportMode.REPLACE) {
            seriesDao.deleteAll()
            gameDao.deleteAll()
            playerDao.deleteAll()
        }
        val playersBefore = playerDao.getAll().size
        val players = file.players.associate { it.id to playerId(it) }
        val games = GameImport(existingGames())
        file.papayoo.map { PapayooBackupMapper.toDomain(it, players::getValue) }.sortedBy { it.createdAt }.forEach {
            games.add(GameType.PAPAYOO, it.id, it.createdAt, it.setup.players) { ids ->
                papayooWriter.insert(it.copy(sourceGameId = ids[it.sourceGameId]))
            }
        }
        file.skyjo.map { SkyjoBackupMapper.toDomain(it, players::getValue) }.sortedBy { it.createdAt }.forEach {
            games.add(GameType.SKYJO, it.id, it.createdAt, it.setup.players) { ids ->
                skyjoWriter.insert(it.copy(sourceGameId = ids[it.sourceGameId]))
            }
        }
        file.series.forEach { importSeries(it, games) }
        ImportResult(games.added, games.skipped, playersAdded = playerDao.getAll().size - playersBefore)
    }

    /** Ajoute les parties à la série de même nom, ou à une nouvelle. */
    private suspend fun importSeries(series: BackupSeries, games: GameImport) {
        if (series.games.isEmpty()) return
        val name = PlayerNames.clean(series.name)
        val key = PlayerNames.key(name)
        val id = seriesDao.findByKey(series.type, key)?.id
            ?: seriesDao.insert(SeriesEntity(type = series.type, name = name, nameKey = key))
        seriesDao.addGames(series.games.map { SeriesGameEntity(id, games.idOf(it)) })
    }

    /** Joueur de même nom, avec son icône actuelle, ou nouveau joueur avec l'icône du fichier. */
    private suspend fun playerId(player: BackupPlayer): PlayerId {
        val name = PlayerNames.clean(player.name)
        val key = PlayerNames.key(name)
        val id = playerDao.findByKey(key)?.id
            ?: playerDao.insert(
                PlayerEntity(name = name, nameKey = key, createdAt = timeSource.now(), icon = icon(player.icon)),
            )
        return PlayerId(id)
    }

    /** Icône du fichier si elle existe dans le catalogue, sinon une icône libre tirée au hasard. */
    private suspend fun icon(icon: String?): String =
        icon?.takeIf { PlayerIcons.find(it) != null } ?: PlayerIcons.randomId(playerDao.getAll().map { it.icon })

    private suspend fun existingGames(): Map<GameKey, Long> = gameDao.getAll().associate { (game, seats) ->
        GameKey(game.type, game.createdAt, seats.sortedBy { it.seat }.map { it.playerId }) to game.id
    }

    /** Ce qui désigne la même partie dans deux bases. */
    private data class GameKey(val type: String, val createdAt: Long, val seats: List<Long>)

    /** Suit les parties importées : identifiant dans la base de chaque partie du fichier, ajouts et doublons. */
    private class GameImport(private val existing: Map<GameKey, Long>) {
        private val ids = mutableMapOf<Long?, Long>()
        var added = 0
            private set
        var skipped = 0
            private set

        /** Identifiant dans la base d'une partie du fichier, déjà importée. */
        fun idOf(fileId: Long): Long = ids.getValue(fileId)

        /** [insert] reçoit les identifiants déjà connus, pour relier une copie à sa partie d'origine. */
        suspend fun add(
            type: GameType,
            fileId: Long,
            createdAt: Long,
            seats: List<PlayerId>,
            insert: suspend (Map<Long?, Long>) -> Long,
        ) {
            val known = existing[GameKey(type.code, createdAt, seats.map { it.value })]
            if (known == null) added++ else skipped++
            ids[fileId] = known ?: insert(ids)
        }
    }
}
