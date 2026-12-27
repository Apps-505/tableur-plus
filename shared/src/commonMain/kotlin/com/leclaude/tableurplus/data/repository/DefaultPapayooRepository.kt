package com.leclaude.tableurplus.data.repository

import androidx.room3.withWriteTransaction
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.db.papayoo.PapayooEntryMapper
import com.leclaude.tableurplus.data.db.papayoo.PapayooGameWriter
import com.leclaude.tableurplus.data.db.papayoo.PapayooMapper
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEditing
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameLifecycle
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRules
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundScorer
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Suppress("TooManyFunctions") // Une fonction par opération de l'interface.
class DefaultPapayooRepository(private val database: TableurPlusDatabase, private val timeSource: TimeSource) :
    PapayooRepository {

    private val gameDao = database.gameDao()
    private val papayooDao = database.papayooDao()
    private val writer = PapayooGameWriter(database)

    override fun observeGames(): Flow<List<PapayooSavedGame>> =
        papayooDao.observeAll().map { games -> games.map(PapayooMapper::toDomain) }

    override fun observeGame(gameId: Long): Flow<PapayooSavedGame?> =
        papayooDao.observe(gameId).map { it?.let(PapayooMapper::toDomain) }

    override suspend fun createGame(setup: PapayooGameSetup, target: Int): Long {
        require(target > 0) { "La cible doit être positive : $target" }
        return database.withWriteTransaction { writer.insert(newGame(setup, target)) }
    }

    override suspend fun saveDraft(gameId: Long, draft: PapayooRoundDraft) = database.withWriteTransaction {
        val game = loadRunning(gameId)
        require(game.progress.nextRound.players.containsAll(draft.bets.keys)) { "Pari d'un joueur absent de la partie" }
        writer.replaceDraft(gameId, draft)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun saveEntry(gameId: Long, entry: PapayooEntryDraft) = database.withWriteTransaction {
        val game = loadRunning(gameId)
        require(game.progress.nextRound.players.containsAll(entry.players)) { "Saisie d'un joueur absent de la partie" }
        replaceEntry(gameId, entry)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun addRound(gameId: Long, input: PapayooRoundInput) = database.withWriteTransaction {
        val game = loadRunning(gameId)
        requireValid(input, game.progress.nextRound)
        val record = PapayooRoundRecord(input = input, target = game.target)
        writer.insertRound(gameId, game.records.size + 1, record)
        writer.replaceDraft(gameId, PapayooRoundDraft.EMPTY)
        replaceEntry(gameId, PapayooEntryDraft.EMPTY)
        saveChanged(game.copy(records = game.records + record))
    }

    override suspend fun replaceLastRound(gameId: Long, input: PapayooRoundInput) = database.withWriteTransaction {
        val game = load(gameId)
        val last = requireNotNull(game.progress.rounds.lastOrNull()) { "La partie $gameId n'a aucune manche" }
        // Une manche corrigée garde ses propres règles (joueurs, variantes) et sa cible.
        requireValid(input, last.rules)
        val record = last.record.copy(input = input)
        gameDao.deleteRound(gameId, last.number)
        writer.insertRound(gameId, last.number, record)
        saveChanged(game.copy(records = game.records.dropLast(1) + record))
    }

    override suspend fun deleteLastRound(gameId: Long) = database.withWriteTransaction {
        val game = load(gameId)
        val last = game.records.size
        require(last > 0) { "La partie $gameId n'a aucune manche" }
        gameDao.deleteRound(gameId, last)
        // Un changement prévu après la manche supprimée ne précède plus aucune manche : il est annulé, cible comprise.
        gameDao.deleteChangesFrom(gameId, last + 1)
        val base = PapayooGameEditing.base(game)
        papayooDao.setTarget(gameId, base.target)
        val updated = base.copy(records = base.records.dropLast(1))
        // Les joueurs ont pu changer avec le changement supprimé : la saisie en cours ne vaut plus.
        val players = updated.progress.nextRound.players
        if (!players.containsAll(game.entry.players)) replaceEntry(gameId, PapayooEntryDraft.EMPTY)
        if (!players.containsAll(game.draft.bets.keys)) writer.replaceDraft(gameId, PapayooRoundDraft.EMPTY)
        saveChanged(updated)
    }

    override suspend fun editGame(gameId: Long, edit: PapayooGameEdit) = database.withWriteTransaction {
        val game = load(gameId)
        val change = PapayooGameEditing.change(edit, game)
        gameDao.deleteChangesFrom(gameId, game.records.size + 1)
        change?.let { writer.insertChange(gameId, it) }
        papayooDao.setTarget(gameId, edit.target)
        writer.replaceDraft(gameId, PapayooGameEditing.draftAfter(edit, game))
        replaceEntry(gameId, PapayooGameEditing.entryAfter(edit, game))
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun finishGame(gameId: Long) = database.withWriteTransaction {
        loadRunning(gameId)
        gameDao.setFinish(gameId, timeSource.now(), manually = true)
    }

    override suspend fun resumeGame(gameId: Long, newTarget: Int?) = database.withWriteTransaction {
        val game = load(gameId)
        require(game.isFinished) { "La partie $gameId est déjà en cours" }
        papayooDao.setTarget(gameId, PapayooGameLifecycle.targetForResume(game.progress, newTarget))
        gameDao.setFinish(gameId, at = null, manually = false)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun touchGame(gameId: Long) = gameDao.touch(gameId, timeSource.now())

    override suspend fun duplicateGame(gameId: Long, newTarget: Int?): Long = database.withWriteTransaction {
        val game = load(gameId)
        val target = PapayooGameLifecycle.targetForResume(game.progress, newTarget)
        writer.insert(
            newGame(game.setup, target).copy(
                sourceGameId = gameId,
                records = game.records.map { it.copy(inherited = true) },
                changes = game.changes,
            ),
        )
    }

    /** Partie sans manche, créée maintenant. */
    private fun newGame(setup: PapayooGameSetup, target: Int) = PapayooSavedGame(
        id = 0,
        createdAt = timeSource.now(),
        setup = setup,
        records = emptyList(),
        target = target,
        finish = null,
    )

    private suspend fun replaceEntry(gameId: Long, entry: PapayooEntryDraft) =
        papayooDao.replaceEntry(gameId, entry.detailed, PapayooEntryMapper.toEntities(gameId, entry))

    private suspend fun load(gameId: Long): PapayooSavedGame =
        PapayooMapper.toDomain(requireNotNull(papayooDao.get(gameId)) { "Partie $gameId introuvable" })

    private suspend fun loadRunning(gameId: Long): PapayooSavedGame =
        load(gameId).also { require(!it.isFinished) { "La partie $gameId est terminée" } }

    /** Enregistre l'utilisation et l'état de fin de la partie, d'après les manches de [updated]. */
    private suspend fun saveChanged(updated: PapayooSavedGame) {
        val now = timeSource.now()
        gameDao.touch(updated.id, now)
        val finish = PapayooGameLifecycle.finishAfterChange(updated.progress, updated.finish, now)
        if (finish != updated.finish) gameDao.setFinish(updated.id, finish?.at, finish?.manual ?: false)
    }

    private fun requireValid(input: PapayooRoundInput, rules: PapayooRoundRules) {
        val errors = PapayooRoundScorer.validate(input, rules.players, rules.variants)
        require(errors.isEmpty()) { "Saisie de manche invalide : $errors" }
    }
}
