package com.leclaude.tableurplus.data.db.counter

import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import com.leclaude.tableurplus.data.db.SetupChangeEntity
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.domain.counter.rules.CounterEndChange
import com.leclaude.tableurplus.domain.counter.rules.CounterRoundRecord
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame

/** Jeu des parties d'un compteur, dans la colonne `type` : ne change jamais. */
const val COUNTER_TYPE = "counter"

/** Écrit une partie d'un compteur dans les tables communes et dans les siennes ; à appeler dans une transaction. */
class CounterGameWriter(database: TableurPlusDatabase) {
    private val gameDao = database.gameDao()
    private val counterDao = database.counterDao()

    /** Enregistre toute la partie, sauf la saisie en cours. Renvoie son identifiant ; celui de [game] ne sert pas. */
    suspend fun insert(game: CounterSavedGame): Long {
        val gameId = gameDao.createGame(
            GameEntity(
                type = COUNTER_TYPE,
                createdAt = game.createdAt,
                lastActivityAt = game.lastActivityAt,
                finishedAt = game.finish?.at,
                finishedManually = game.finish?.manual ?: false,
                sourceGameId = game.sourceGameId,
            ),
            game.players.map { it.value },
        )
        counterDao.insertGame(CounterGameEntity(gameId, game.counter.id, CounterMapper.toColumns(game.end)))
        game.records.forEachIndexed { index, record -> insertRound(gameId, index + 1, record) }
        game.changes.forEach { insertChange(gameId, it) }
        return gameId
    }

    suspend fun insertRound(gameId: Long, number: Int, record: CounterRoundRecord) {
        val roundId = gameDao.insertRound(RoundEntity(gameId = gameId, number = number, inherited = record.inherited))
        counterDao.insertScores(
            record.scores.map { (player, points) -> CounterScoreEntity(roundId, player.value, points) },
        )
    }

    suspend fun insertChange(gameId: Long, change: CounterEndChange) {
        val changeId = gameDao.insertChange(SetupChangeEntity(gameId = gameId, beforeRound = change.beforeRound))
        counterDao.insertChange(CounterSetupChangeEntity(changeId, CounterMapper.toColumns(change.end)))
    }
}
