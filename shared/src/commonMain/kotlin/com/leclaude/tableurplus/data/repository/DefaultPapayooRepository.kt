package com.leclaude.tableurplus.data.repository

import androidx.room3.withWriteTransaction
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import com.leclaude.tableurplus.data.db.SetupChangeEntity
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.db.papayoo.PapayooEntryMapper
import com.leclaude.tableurplus.data.db.papayoo.PapayooMapper
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.rules.GameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.GameEditing
import com.leclaude.tableurplus.domain.papayoo.rules.GameLifecycle
import com.leclaude.tableurplus.domain.papayoo.rules.GameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundScorer
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange
import com.leclaude.tableurplus.domain.papayoo.rules.RoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.RoundRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Suppress("TooManyFunctions") // Une fonction par opération de l'interface.
class DefaultPapayooRepository(private val database: TableurPlusDatabase, private val timeSource: TimeSource) :
    PapayooRepository {

    private val gameDao = database.gameDao()
    private val papayooDao = database.papayooDao()

    override fun observeGames(): Flow<List<PapayooSavedGame>> =
        papayooDao.observeAll().map { games -> games.map(PapayooMapper::toDomain) }

    override fun observeGame(gameId: Long): Flow<PapayooSavedGame?> =
        papayooDao.observe(gameId).map { it?.let(PapayooMapper::toDomain) }

    override suspend fun createGame(setup: GameSetup, target: Int): Long {
        require(target > 0) { "La cible doit être positive : $target" }
        return database.withWriteTransaction { insertGame(setup, target, sourceGameId = null) }
    }

    override suspend fun saveDraft(gameId: Long, draft: PapayooRoundDraft) = database.withWriteTransaction {
        val game = loadRunning(gameId)
        require(game.progress.nextRound.players.containsAll(draft.bets.keys)) { "Pari d'un joueur absent de la partie" }
        replaceDraft(gameId, draft)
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
        val record = RoundRecord(input = input, target = game.target)
        insertRound(gameId, game.records.size + 1, record)
        replaceDraft(gameId, PapayooRoundDraft.EMPTY)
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
        insertRound(gameId, last.number, record)
        saveChanged(game.copy(records = game.records.dropLast(1) + record))
    }

    override suspend fun deleteLastRound(gameId: Long) = database.withWriteTransaction {
        val game = load(gameId)
        val last = game.records.size
        require(last > 0) { "La partie $gameId n'a aucune manche" }
        gameDao.deleteRound(gameId, last)
        // Un changement prévu après la manche supprimée ne précède plus aucune manche.
        gameDao.deleteChangesFrom(gameId, last + 1)
        val updated = game.copy(
            records = game.records.dropLast(1),
            changes = game.changes.filter { it.beforeRound <= last },
        )
        // Les joueurs ont pu changer avec le changement supprimé : la saisie en cours ne vaut plus.
        val players = updated.progress.nextRound.players
        if (!players.containsAll(game.entry.players)) replaceEntry(gameId, PapayooEntryDraft.EMPTY)
        if (!players.containsAll(game.draft.bets.keys)) replaceDraft(gameId, PapayooRoundDraft.EMPTY)
        saveChanged(updated)
    }

    override suspend fun editGame(gameId: Long, edit: GameEdit) = database.withWriteTransaction {
        val game = load(gameId)
        val change = GameEditing.change(edit, game)
        gameDao.deleteChangesFrom(gameId, game.records.size + 1)
        change?.let { insertChange(gameId, it) }
        papayooDao.setTarget(gameId, edit.target)
        replaceDraft(gameId, GameEditing.draftAfter(edit, game))
        replaceEntry(gameId, GameEditing.entryAfter(edit, game))
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun finishGame(gameId: Long) = database.withWriteTransaction {
        loadRunning(gameId)
        gameDao.setFinish(gameId, timeSource.now(), manually = true)
    }

    override suspend fun resumeGame(gameId: Long, newTarget: Int?) = database.withWriteTransaction {
        val game = load(gameId)
        require(game.isFinished) { "La partie $gameId est déjà en cours" }
        papayooDao.setTarget(gameId, GameLifecycle.targetForResume(game.progress, newTarget))
        gameDao.setFinish(gameId, at = null, manually = false)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun touchGame(gameId: Long) = gameDao.touch(gameId, timeSource.now())

    override suspend fun duplicateGame(gameId: Long, newTarget: Int?): Long = database.withWriteTransaction {
        val game = load(gameId)
        val target = GameLifecycle.targetForResume(game.progress, newTarget)
        val copyId = insertGame(game.setup, target, sourceGameId = gameId)
        game.records.forEachIndexed { index, record -> insertRound(copyId, index + 1, record.copy(inherited = true)) }
        game.changes.forEach { insertChange(copyId, it) }
        copyId
    }

    private suspend fun insertGame(setup: GameSetup, target: Int, sourceGameId: Long?): Long {
        val now = timeSource.now()
        val gameId = gameDao.createGame(
            GameEntity(
                type = GameType.PAPAYOO.code,
                createdAt = now,
                lastActivityAt = now,
                sourceGameId = sourceGameId,
            ),
            setup.players.map { it.value },
        )
        papayooDao.insertSettings(PapayooMapper.toSettingsEntity(gameId, setup, target))
        return gameId
    }

    private suspend fun insertRound(gameId: Long, number: Int, record: RoundRecord) {
        val roundId = gameDao.insertRound(RoundEntity(gameId = gameId, number = number, inherited = record.inherited))
        papayooDao.insertRound(PapayooMapper.toRoundEntity(roundId, record))
        papayooDao.insertScores(PapayooMapper.toScoreEntities(roundId, record.input))
    }

    private suspend fun insertChange(gameId: Long, change: PapayooSetupChange) {
        val changeId = gameDao.insertChange(SetupChangeEntity(gameId = gameId, beforeRound = change.beforeRound))
        gameDao.insertChangePlayers(PapayooMapper.toChangePlayerEntities(changeId, change))
        papayooDao.insertChange(PapayooMapper.toChangeEntity(changeId, change))
    }

    private suspend fun replaceDraft(gameId: Long, draft: PapayooRoundDraft) =
        papayooDao.replaceDraft(gameId, draft.papayooSuit?.name, PapayooMapper.toDraftBets(gameId, draft))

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
        val finish = GameLifecycle.finishAfterChange(updated.progress, updated.finish, now)
        if (finish != updated.finish) gameDao.setFinish(updated.id, finish?.at, finish?.manual ?: false)
    }

    private fun requireValid(input: PapayooRoundInput, rules: RoundRules) {
        val errors = PapayooRoundScorer.validate(input, rules.players, rules.variants)
        require(errors.isEmpty()) { "Saisie de manche invalide : $errors" }
    }
}
