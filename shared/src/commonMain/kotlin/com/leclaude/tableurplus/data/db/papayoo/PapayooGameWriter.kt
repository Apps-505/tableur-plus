package com.leclaude.tableurplus.data.db.papayoo

import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import com.leclaude.tableurplus.data.db.SetupChangeEntity
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange
import kotlinx.coroutines.flow.map

/** Écrit une partie de Papayoo dans les tables communes et dans celles du jeu ; à appeler dans une transaction. */
class PapayooGameWriter(database: TableurPlusDatabase) {
    private val gameDao = database.gameDao()
    private val papayooDao = database.papayooDao()

    /** Enregistre la partie, sauf la fin de manche en cours. Renvoie son identifiant ; celui de [game] ne sert pas. */
    suspend fun insert(game: PapayooSavedGame): Long {
        val gameId = gameDao.createGame(
            GameEntity(
                type = GameType.PAPAYOO.code,
                createdAt = game.createdAt,
                lastActivityAt = game.lastActivityAt,
                finishedAt = game.finish?.at,
                finishedManually = game.finish?.manual ?: false,
                sourceGameId = game.sourceGameId,
            ),
            game.setup.players.map { it.value },
        )
        papayooDao.insertSettings(PapayooMapper.toSettingsEntity(gameId, game.setup, game.target))
        game.records.forEachIndexed { index, record -> insertRound(gameId, index + 1, record) }
        game.changes.forEach { insertChange(gameId, it) }
        replaceDraft(gameId, game.draft)
        return gameId
    }

    suspend fun insertRound(gameId: Long, number: Int, record: PapayooRoundRecord) {
        val roundId = gameDao.insertRound(RoundEntity(gameId = gameId, number = number, inherited = record.inherited))
        papayooDao.insertRound(PapayooMapper.toRoundEntity(roundId, record))
        papayooDao.insertScores(PapayooMapper.toScoreEntities(roundId, record.input))
    }

    suspend fun insertChange(gameId: Long, change: PapayooSetupChange) {
        val changeId = gameDao.insertChange(SetupChangeEntity(gameId = gameId, beforeRound = change.beforeRound))
        gameDao.insertChangePlayers(PapayooMapper.toChangePlayerEntities(changeId, change))
        papayooDao.insertChange(PapayooMapper.toChangeEntity(changeId, change))
    }

    suspend fun replaceDraft(gameId: Long, draft: PapayooRoundDraft) =
        papayooDao.replaceDraft(gameId, draft.papayooSuit?.name, PapayooMapper.toDraftBets(gameId, draft))
}
