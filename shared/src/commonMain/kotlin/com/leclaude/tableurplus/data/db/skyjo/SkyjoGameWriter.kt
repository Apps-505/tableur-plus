package com.leclaude.tableurplus.data.db.skyjo

import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import com.leclaude.tableurplus.data.db.SetupChangeEntity
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange
import kotlinx.coroutines.flow.map

/** Écrit une partie de Skyjo dans les tables communes et dans celles du jeu ; à appeler dans une transaction. */
class SkyjoGameWriter(database: TableurPlusDatabase) {
    private val gameDao = database.gameDao()
    private val skyjoDao = database.skyjoDao()

    /** Enregistre toute la partie, sauf la saisie en cours. Renvoie son identifiant ; celui de [game] ne sert pas. */
    suspend fun insert(game: SkyjoSavedGame): Long {
        val gameId = gameDao.createGame(
            GameEntity(
                type = GameType.SKYJO.code,
                createdAt = game.createdAt,
                lastActivityAt = game.lastActivityAt,
                finishedAt = game.finish?.at,
                finishedManually = game.finish?.manual ?: false,
                sourceGameId = game.sourceGameId,
            ),
            game.setup.players.map { it.value },
        )
        skyjoDao.insertGame(SkyjoMapper.toGameEntity(gameId, game.setup.settings))
        game.records.forEachIndexed { index, record -> insertRound(gameId, index + 1, record) }
        game.changes.forEach { insertChange(gameId, it) }
        game.usedKits.forEach { skyjoDao.insertUsedKit(gameId, it.value) }
        return gameId
    }

    suspend fun insertRound(gameId: Long, number: Int, record: SkyjoRoundRecord) {
        val roundId = gameDao.insertRound(RoundEntity(gameId = gameId, number = number, inherited = record.inherited))
        skyjoDao.insertRound(SkyjoMapper.toRoundEntity(roundId, record.input))
        skyjoDao.insertScores(SkyjoMapper.toScoreEntities(roundId, record.input))
    }

    suspend fun insertChange(gameId: Long, change: SkyjoSetupChange) {
        val changeId = gameDao.insertChange(SetupChangeEntity(gameId = gameId, beforeRound = change.beforeRound))
        gameDao.insertChangePlayers(SkyjoMapper.toChangePlayerEntities(changeId, change))
        skyjoDao.insertChange(SkyjoMapper.toChangeEntity(changeId, change))
    }
}
