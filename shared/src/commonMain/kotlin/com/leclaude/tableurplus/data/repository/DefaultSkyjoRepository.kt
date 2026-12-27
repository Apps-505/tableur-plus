package com.leclaude.tableurplus.data.repository

import androidx.room3.withWriteTransaction
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.db.skyjo.SkyjoGameWriter
import com.leclaude.tableurplus.data.db.skyjo.SkyjoMapper
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEdit
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEditing
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameLifecycle
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRules
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundScorer
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Suppress("TooManyFunctions") // Une fonction par opération de l'interface.
class DefaultSkyjoRepository(private val database: TableurPlusDatabase, private val timeSource: TimeSource) :
    SkyjoRepository {

    private val gameDao = database.gameDao()
    private val skyjoDao = database.skyjoDao()
    private val writer = SkyjoGameWriter(database)

    override fun observeGames(): Flow<List<SkyjoSavedGame>> =
        skyjoDao.observeAll().map { games -> games.map(SkyjoMapper::toDomain) }

    override fun observeGame(gameId: Long): Flow<SkyjoSavedGame?> =
        skyjoDao.observe(gameId).map { it?.let(SkyjoMapper::toDomain) }

    override suspend fun createGame(setup: SkyjoGameSetup): Long =
        database.withWriteTransaction { writer.insert(newGame(setup)) }

    override suspend fun saveDraft(gameId: Long, draft: SkyjoRoundDraft) = database.withWriteTransaction {
        val game = loadRunning(gameId)
        require(game.progress.nextRound.players.containsAll(draft.players)) {
            "Saisie d'un joueur qui n'est pas en jeu"
        }
        replaceDraft(gameId, draft)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun addRound(gameId: Long, input: SkyjoRoundInput) = database.withWriteTransaction {
        val game = loadRunning(gameId)
        requireValid(input, game.progress.nextRound)
        val record = SkyjoRoundRecord(input)
        writer.insertRound(gameId, game.records.size + 1, record)
        replaceDraft(gameId, SkyjoRoundDraft.EMPTY)
        skyjoDao.clearUsedKits(gameId)
        saveChanged(game.copy(records = game.records + record))
    }

    override suspend fun replaceLastRound(gameId: Long, input: SkyjoRoundInput) = database.withWriteTransaction {
        val game = load(gameId)
        val last = requireNotNull(game.progress.rounds.lastOrNull()) { "La partie $gameId n'a aucune manche" }
        // Une manche corrigée garde ses propres règles (joueurs, variantes).
        requireValid(input, last.rules)
        val record = last.record.copy(input = input)
        gameDao.deleteRound(gameId, last.number)
        writer.insertRound(gameId, last.number, record)
        skyjoDao.clearUsedKits(gameId)
        saveChanged(game.copy(records = game.records.dropLast(1) + record))
    }

    override suspend fun deleteLastRound(gameId: Long) = database.withWriteTransaction {
        val game = load(gameId)
        val last = game.records.size
        require(last > 0) { "La partie $gameId n'a aucune manche" }
        gameDao.deleteRound(gameId, last)
        // Un changement prévu après la manche supprimée ne précède plus aucune manche.
        gameDao.deleteChangesFrom(gameId, last + 1)
        skyjoDao.clearUsedKits(gameId)
        saveChanged(
            game.copy(records = game.records.dropLast(1), changes = game.changes.filter { it.beforeRound <= last }),
        )
    }

    override suspend fun setKitUsed(gameId: Long, player: PlayerId, used: Boolean) = database.withWriteTransaction {
        val game = loadRunning(gameId)
        require(player in game.progress.kitHolders) { "Ce joueur n'a pas de kit de secours" }
        if (used) skyjoDao.insertUsedKit(gameId, player.value) else skyjoDao.deleteUsedKit(gameId, player.value)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun editGame(gameId: Long, edit: SkyjoGameEdit) = database.withWriteTransaction {
        applyEdit(loadRunning(gameId), edit)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun finishGame(gameId: Long) = database.withWriteTransaction {
        loadRunning(gameId)
        gameDao.setFinish(gameId, timeSource.now(), manually = true)
    }

    override suspend fun resumeGame(gameId: Long, newEnd: SkyjoGameEnd?) = database.withWriteTransaction {
        val game = load(gameId)
        require(game.isFinished) { "La partie $gameId est déjà en cours" }
        reopen(game, newEnd)
        gameDao.setFinish(gameId, at = null, manually = false)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun touchGame(gameId: Long) = gameDao.touch(gameId, timeSource.now())

    override suspend fun duplicateGame(gameId: Long, newEnd: SkyjoGameEnd?): Long = database.withWriteTransaction {
        val game = load(gameId)
        val copyId = writer.insert(
            newGame(game.setup).copy(
                sourceGameId = gameId,
                records = game.records.map { it.copy(inherited = true) },
                changes = game.changes,
            ),
        )
        reopen(game.copy(id = copyId), newEnd)
        copyId
    }

    /** Applique [newEnd] s'il est fourni, puis vérifie que la partie peut continuer. */
    private suspend fun reopen(game: SkyjoSavedGame, newEnd: SkyjoGameEnd?) {
        if (newEnd == null) {
            require(!game.progress.isOver) { "Une nouvelle limite ou un nouveau nombre de manches est nécessaire" }
        } else {
            applyEdit(game, SkyjoGameEditing.withEnd(game, newEnd))
        }
    }

    private suspend fun applyEdit(game: SkyjoSavedGame, edit: SkyjoGameEdit) {
        val change = SkyjoGameEditing.change(edit, game)
        gameDao.deleteChangesFrom(game.id, game.records.size + 1)
        change?.let { writer.insertChange(game.id, it) }
    }

    /** Partie sans manche, créée maintenant. */
    private fun newGame(setup: SkyjoGameSetup) =
        SkyjoSavedGame(id = 0, createdAt = timeSource.now(), setup = setup, records = emptyList(), finish = null)

    private suspend fun replaceDraft(gameId: Long, draft: SkyjoRoundDraft) =
        skyjoDao.replaceDraft(gameId, draft.closer?.value, SkyjoMapper.toDraftScores(gameId, draft))

    private suspend fun load(gameId: Long): SkyjoSavedGame =
        SkyjoMapper.toDomain(requireNotNull(skyjoDao.get(gameId)) { "Partie $gameId introuvable" })

    private suspend fun loadRunning(gameId: Long): SkyjoSavedGame =
        load(gameId).also { require(!it.isFinished) { "La partie $gameId est terminée" } }

    /** Enregistre l'utilisation et l'état de fin de la partie, d'après les manches de [updated]. */
    private suspend fun saveChanged(updated: SkyjoSavedGame) {
        val now = timeSource.now()
        gameDao.touch(updated.id, now)
        val finish = SkyjoGameLifecycle.finishAfterChange(updated.progress, updated.finish, now)
        if (finish != updated.finish) gameDao.setFinish(updated.id, finish?.at, finish?.manual ?: false)
    }

    private fun requireValid(input: SkyjoRoundInput, rules: SkyjoRoundRules) {
        val errors = SkyjoRoundScorer.validate(input, rules.players)
        require(errors.isEmpty()) { "Saisie de manche invalide : $errors" }
    }
}
