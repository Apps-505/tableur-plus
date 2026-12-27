package com.leclaude.tableurplus.data.repository

import androidx.room3.withWriteTransaction
import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.domain.repository.GameRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.Long
import kotlin.collections.List

class DefaultGameRepository(private val database: TableurPlusDatabase) : GameRepository {

    private val gameDao = database.gameDao()

    override suspend fun deleteGame(gameId: Long) = database.withWriteTransaction {
        val game = requireNotNull(gameDao.get(gameId)) { "Partie $gameId introuvable" }
        val copies = gameDao.copiesOf(gameId)
        if (copies.isNotEmpty()) handOver(gameId, copies)
        // La plus ancienne copie prend la place de la partie supprimée ; les autres deviennent ses copies.
        copies.forEachIndexed { index, copy ->
            gameDao.setSource(copy.id, if (index == 0) game.sourceGameId else copies.first().id)
        }
        gameDao.deleteGame(gameId)
        database.seriesDao().deleteEmpty()
    }

    /** Donne chaque manche jouée dans la partie à la première copie qui l'a encore. */
    private suspend fun handOver(gameId: Long, copies: List<GameEntity>) {
        val copied = copies.map { copy -> gameDao.roundsOf(copy.id).filter { it.inherited }.associateBy { it.number } }
        gameDao.roundsOf(gameId).filterNot { it.inherited }.forEach { round ->
            copied.firstNotNullOfOrNull { it[round.number] }?.let { gameDao.setRoundInherited(it.id, false) }
        }
    }
}
