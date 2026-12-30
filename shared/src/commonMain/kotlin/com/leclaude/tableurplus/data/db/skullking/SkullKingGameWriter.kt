package com.leclaude.tableurplus.data.db.skullking

import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame

/** Écrit une partie de Skull King dans les tables communes et dans les siennes ; à appeler dans une transaction. */
class SkullKingGameWriter(database: TableurPlusDatabase) {
    private val gameDao = database.gameDao()
    private val skullKingDao = database.skullKingDao()

    /** Enregistre toute la partie, sauf la saisie en cours. Renvoie son identifiant ; celui de [game] ne sert pas. */
    suspend fun insert(game: SkullKingSavedGame): Long {
        val gameId = gameDao.createGame(
            GameEntity(
                type = GAME_TYPE,
                createdAt = game.createdAt,
                lastActivityAt = game.lastActivityAt,
                finishedAt = game.finish?.at,
                finishedManually = game.finish?.manual ?: false,
                sourceGameId = game.sourceGameId,
            ),
            game.setup.players.map { it.value },
        )
        skullKingDao.insertSettings(SkullKingMapper.toGameEntity(gameId, game))
        game.records.forEachIndexed { index, record -> insertRound(gameId, index + 1, record) }
        return gameId
    }

    suspend fun insertRound(gameId: Long, number: Int, record: SkullKingRoundRecord) {
        val roundId = gameDao.insertRound(RoundEntity(gameId = gameId, number = number, inherited = record.inherited))
        skullKingDao.insertRound(SkullKingMapper.toRoundEntity(roundId, record))
        skullKingDao.insertScores(SkullKingMapper.toScoreEntities(roundId, record.input))
    }

    suspend fun replaceDraft(gameId: Long, draft: SkullKingRoundDraft) {
        skullKingDao.setDraft(gameId, draft.bidsConfirmed, draft.krakenTrick, draft.whaleTrick)
        skullKingDao.deleteDraftScores(gameId)
        skullKingDao.insertDraftScores(SkullKingMapper.toDraftEntities(gameId, draft))
    }

    private companion object {
        /** Type enregistré dans `games` ; définitif. */
        const val GAME_TYPE = "skull_king"
    }
}
