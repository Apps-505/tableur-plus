package com.leclaude.tableurplus.data.backup

import androidx.compose.runtime.key
import androidx.room3.withWriteTransaction
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.db.NO_COUNTER
import com.leclaude.tableurplus.data.db.PlayerEntity
import com.leclaude.tableurplus.data.db.SeriesEntity
import com.leclaude.tableurplus.data.db.SeriesGameEntity
import com.leclaude.tableurplus.data.db.SeriesWithGames
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.db.counter.CounterGameWriter
import com.leclaude.tableurplus.data.db.counter.CounterMapper
import com.leclaude.tableurplus.data.db.papayoo.PapayooGameWriter
import com.leclaude.tableurplus.data.db.papayoo.PapayooMapper
import com.leclaude.tableurplus.data.db.skullking.SkullKingGameWriter
import com.leclaude.tableurplus.data.db.skullking.SkullKingMapper
import com.leclaude.tableurplus.data.db.skyjo.SkyjoGameWriter
import com.leclaude.tableurplus.data.db.skyjo.SkyjoMapper
import com.leclaude.tableurplus.domain.backup.BackupRepository
import com.leclaude.tableurplus.domain.backup.CheckedBackup
import com.leclaude.tableurplus.domain.backup.ImportMode
import com.leclaude.tableurplus.domain.backup.ImportResult
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import kotlinx.coroutines.flow.map

class DefaultBackupRepository(private val database: TableurPlusDatabase, private val timeSource: TimeSource) :
    BackupRepository {
    private val playerDao = database.playerDao()
    private val gameDao = database.gameDao()
    private val seriesDao = database.seriesDao()
    private val papayooWriter = PapayooGameWriter(database)
    private val skyjoWriter = SkyjoGameWriter(database)
    private val counterDao = database.counterDao()
    private val counterWriter = CounterGameWriter(database)
    private val skullKingWriter = SkullKingGameWriter(database)

    override suspend fun export(): String = database.withWriteTransaction {
        BackupMapper.encode(
            players = playerDao.getAll().map { Player(PlayerId(it.id), it.name, it.icon) },
            games = GameType.entries.flatMap { gamesOf(it) },
            series = seriesDao.getAll().mapNotNull(SeriesWithGames::toDomain),
            counters = counterDao.getAllCounters().map {
                CounterBackupMapper.toBackup(CounterMapper.toDomain(it), it.createdAt)
            },
            exportedAt = timeSource.now(),
        )
    }

    /**
     * Lit la base dans la transaction de l'export, sans passer par les dépôts. Sans `else` : un jeu oublié, donc absent
     * des sauvegardes, ne compile pas.
     */
    private suspend fun gamesOf(type: GameType): List<SavedGame> = when (type) {
        GameType.PAPAYOO -> database.papayooDao().getAll().map { SavedGame.Papayoo(PapayooMapper.toDomain(it)) }

        GameType.SKYJO -> database.skyjoDao().getAll().map { SavedGame.Skyjo(SkyjoMapper.toDomain(it)) }

        GameType.COUNTER -> counterDao.getAll().map { SavedGame.Counter(CounterMapper.toDomain(it)) }

        GameType.SKULL_KING ->
            database.skullKingDao().getAll().map { SavedGame.SkullKing(SkullKingMapper.toDomain(it)) }
    }

    // Une partie a toujours des joueurs ; un compteur peut exister sans partie ni joueur.
    override suspend fun hasData(): Boolean =
        playerDao.getAll().isNotEmpty() || counterDao.getAllCounters().isNotEmpty()

    override fun check(text: String): CheckedBackup {
        val file = BackupMapper.decode(text)
        return CheckedBackup(text, gameCount = BackupMapper.games(file, player = ::PlayerId).size)
    }

    override suspend fun import(backup: CheckedBackup, mode: ImportMode): ImportResult = database.withWriteTransaction {
        val file = BackupMapper.decode(backup.text)
        if (mode == ImportMode.REPLACE) {
            seriesDao.deleteAll()
            gameDao.deleteAll()
            counterDao.deleteAllCounters()
            playerDao.deleteAll()
        }
        val playersBefore = playerDao.getAll().size
        val players = file.players.associate { it.id to playerId(it) }
        val counters = CounterImport(counterDao).counters(file)
        val games = GameImport(existingGames())
        // Jeu par jeu, de la plus ancienne à la plus récente : une partie est ajoutée avant ses copies.
        BackupMapper.games(file, counters, players::getValue)
            .sortedWith(compareBy<SavedGame> { it.type }.thenBy { it.createdAt })
            .forEach { saved -> games.add(saved) { ids -> insert(saved, ids) } }
        file.series.forEach { importSeries(it, games) }
        ImportResult(games.added, games.skipped, playersAdded = playerDao.getAll().size - playersBefore)
    }

    private suspend fun insert(saved: SavedGame, ids: Map<Long?, Long>): Long = when (saved) {
        is SavedGame.Papayoo -> papayooWriter.insert(saved.game.copy(sourceGameId = ids[saved.game.sourceGameId]))
        is SavedGame.Skyjo -> skyjoWriter.insert(saved.game.copy(sourceGameId = ids[saved.game.sourceGameId]))
        is SavedGame.Counter -> counterWriter.insert(saved.game.copy(sourceGameId = ids[saved.game.sourceGameId]))
        is SavedGame.SkullKing -> skullKingWriter.insert(saved.game.copy(sourceGameId = ids[saved.game.sourceGameId]))
    }

    /**
     * Ajoute les parties à la série de même nom, ou à une nouvelle. Une partie déjà dans la base peut y être à un autre
     * compteur, renommé depuis : elle va dans une série de ce compteur-là.
     */
    private suspend fun importSeries(series: BackupSeries, games: GameImport) {
        val name = PlayerNames.clean(series.name)
        val key = PlayerNames.key(name)
        series.games.map(games::idOf).groupBy { counterDao.counterOf(it) ?: NO_COUNTER }.forEach { (counter, ids) ->
            val id = seriesDao.findByKey(series.type, counter, key)?.id
                ?: seriesDao.insert(
                    SeriesEntity(type = series.type, counterId = counter, name = name, nameKey = key),
                )
            seriesDao.addGames(ids.map { SeriesGameEntity(id, it) })
        }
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
        suspend fun add(saved: SavedGame, insert: suspend (Map<Long?, Long>) -> Long) {
            val known = existing[GameKey(saved.type.code, saved.createdAt, saved.firstSeats.map { it.value })]
            if (known == null) added++ else skipped++
            ids[saved.id] = known ?: insert(ids)
        }
    }
}
