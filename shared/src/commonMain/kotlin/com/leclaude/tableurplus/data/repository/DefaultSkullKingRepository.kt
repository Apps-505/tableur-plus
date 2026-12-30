package com.leclaude.tableurplus.data.repository

import androidx.room3.withWriteTransaction
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.db.skullking.SkullKingGameWriter
import com.leclaude.tableurplus.data.db.skullking.SkullKingMapper
import com.leclaude.tableurplus.domain.repository.SkullKingRepository
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameLifecycle
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundScorer
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Suppress("TooManyFunctions") // Une fonction par opération de l'interface.
class DefaultSkullKingRepository(private val database: TableurPlusDatabase, private val timeSource: TimeSource) :
    SkullKingRepository {

    private val gameDao = database.gameDao()
    private val skullKingDao = database.skullKingDao()
    private val writer = SkullKingGameWriter(database)

    override fun observeGames(): Flow<List<SkullKingSavedGame>> =
        skullKingDao.observeAll().map { games -> games.map(SkullKingMapper::toDomain) }

    override fun observeGame(gameId: Long): Flow<SkullKingSavedGame?> =
        skullKingDao.observe(gameId).map { it?.let(SkullKingMapper::toDomain) }

    override suspend fun createGame(setup: SkullKingGameSetup): Long = database.withWriteTransaction {
        writer.insert(
            SkullKingSavedGame(0, timeSource.now(), setup, records = emptyList(), finish = null),
        )
    }

    override suspend fun saveDraft(gameId: Long, draft: SkullKingRoundDraft) = database.withWriteTransaction {
        val game = loadRunning(gameId)
        require(game.setup.players.containsAll(draft.players)) { "Saisie d'un joueur absent de la partie" }
        val cards = game.progress.nextDeal.cards
        require((draft.bids.values + draft.tricks.values).all { it in 0..cards }) { "Saisie au-delà de $cards cartes" }
        writer.replaceDraft(gameId, draft)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun addRound(gameId: Long, input: SkullKingRoundInput) = database.withWriteTransaction {
        val game = loadRunning(gameId)
        val deal = game.progress.nextDeal
        requireValid(input, game.setup, deal.cards)
        val record = SkullKingRoundRecord(deal.cards, input)
        writer.insertRound(gameId, deal.number, record)
        writer.replaceDraft(gameId, SkullKingRoundDraft.EMPTY)
        saveChanged(game.copy(records = game.records + record))
    }

    override suspend fun replaceLastRound(gameId: Long, input: SkullKingRoundInput) = database.withWriteTransaction {
        val game = load(gameId)
        val last = requireNotNull(game.records.lastOrNull()) { "La partie $gameId n'a aucune manche" }
        requireValid(input, game.setup, last.cards)
        val record = last.copy(input = input)
        gameDao.deleteRound(gameId, game.records.size)
        writer.insertRound(gameId, game.records.size, record)
        saveChanged(game.copy(records = game.records.dropLast(1) + record))
    }

    override suspend fun deleteLastRound(gameId: Long) = database.withWriteTransaction {
        val game = load(gameId)
        require(game.records.isNotEmpty()) { "La partie $gameId n'a aucune manche" }
        val records = game.records.dropLast(1)
        val roundCount = SkullKingGameLifecycle.roundCountAfterDeletion(game.roundCount, left = records.size)
        gameDao.deleteRound(gameId, game.records.size)
        skullKingDao.setRoundCount(gameId, roundCount)
        // La saisie en cours était celle de la manche d'après, avec une carte de plus.
        writer.replaceDraft(gameId, SkullKingRoundDraft.EMPTY)
        saveChanged(game.copy(records = records, roundCount = roundCount))
    }

    override suspend fun finishGame(gameId: Long) = database.withWriteTransaction {
        require(loadRunning(gameId).records.isNotEmpty()) { "La partie $gameId n'a aucune manche" }
        gameDao.setFinish(gameId, timeSource.now(), manually = true)
    }

    override suspend fun resumeGame(gameId: Long) = database.withWriteTransaction {
        val game = load(gameId)
        require(game.isFinished) { "La partie $gameId est déjà en cours" }
        skullKingDao.setRoundCount(gameId, SkullKingGameLifecycle.roundCountToContinue(game.progress))
        gameDao.setFinish(gameId, at = null, manually = false)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun touchGame(gameId: Long) = gameDao.touch(gameId, timeSource.now())

    override suspend fun duplicateGame(gameId: Long): Long = database.withWriteTransaction {
        val game = load(gameId)
        val now = timeSource.now()
        writer.insert(
            game.copy(
                createdAt = now,
                lastActivityAt = now,
                finish = null,
                sourceGameId = gameId,
                records = game.records.map { it.copy(inherited = true) },
                roundCount = SkullKingGameLifecycle.roundCountToContinue(game.progress),
            ),
        )
    }

    private fun requireValid(input: SkullKingRoundInput, setup: SkullKingGameSetup, cards: Int) {
        val errors = SkullKingRoundScorer.validate(input, setup, cards)
        require(errors.isEmpty()) { "Manche invalide : $errors" }
    }

    private suspend fun load(gameId: Long): SkullKingSavedGame =
        SkullKingMapper.toDomain(requireNotNull(skullKingDao.get(gameId)) { "Partie $gameId introuvable" })

    private suspend fun loadRunning(gameId: Long): SkullKingSavedGame =
        load(gameId).also { require(!it.isFinished) { "La partie $gameId est terminée" } }

    /** Enregistre l'utilisation et l'état de fin de la partie, d'après les manches de [updated]. */
    private suspend fun saveChanged(updated: SkullKingSavedGame) {
        val now = timeSource.now()
        gameDao.touch(updated.id, now)
        val finish = SkullKingGameLifecycle.finishAfterChange(updated.progress, updated.finish, now)
        if (finish != updated.finish) gameDao.setFinish(updated.id, finish?.at, finish?.manual ?: false)
    }
}
