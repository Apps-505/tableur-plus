package com.leclaude.tableurplus.data.repository

import androidx.room3.withWriteTransaction
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.db.counter.CounterDraftScoreEntity
import com.leclaude.tableurplus.data.db.counter.CounterGameWriter
import com.leclaude.tableurplus.data.db.counter.CounterMapper
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterNames
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.counter.rules.CounterGameEditing
import com.leclaude.tableurplus.domain.counter.rules.CounterGameEngine
import com.leclaude.tableurplus.domain.counter.rules.CounterGameLifecycle
import com.leclaude.tableurplus.domain.counter.rules.CounterRoundRecord
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.repository.CounterNameError
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.CounterUse
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Suppress("TooManyFunctions") // Une fonction par opération de l'interface.
class DefaultCounterRepository(private val database: TableurPlusDatabase, private val timeSource: TimeSource) :
    CounterRepository {

    private val gameDao = database.gameDao()
    private val counterDao = database.counterDao()
    private val writer = CounterGameWriter(database)

    override fun observeCounters(): Flow<List<CounterUse>> = counterDao.observeCounters().map { counters ->
        counters.map { CounterUse(CounterMapper.toDomain(it.counter), it.games) }
    }

    override suspend fun createCounter(counter: Counter): Result<Long> = database.withWriteTransaction {
        requireIcon(counter)
        val error = nameError(counter.name, renamed = null)
        if (error != null) {
            Result.failure(error)
        } else {
            Result.success(counterDao.insertCounter(CounterMapper.toEntity(counter.copy(id = 0), timeSource.now())))
        }
    }

    override suspend fun updateCounter(counter: Counter): Result<Unit> = database.withWriteTransaction {
        requireIcon(counter)
        val before = requireCounter(counter.id)
        require(before.scoreOrder == counter.order || counterDao.gameCount(counter.id) == 0) {
            "Le sens d'un compteur déjà utilisé ne change plus"
        }
        val error = nameError(counter.name, renamed = counter.id)
        if (error != null) {
            Result.failure(error)
        } else {
            counterDao.updateCounter(CounterMapper.toEntity(counter, before.createdAt))
            Result.success(Unit)
        }
    }

    override suspend fun deleteCounter(counterId: Long): Boolean = counterDao.deleteUnused(counterId) > 0

    override fun observeGames(): Flow<List<CounterSavedGame>> =
        counterDao.observeAll().map { games -> games.map(CounterMapper::toDomain) }

    override fun observeGame(gameId: Long): Flow<CounterSavedGame?> =
        counterDao.observe(gameId).map { it?.let(CounterMapper::toDomain) }

    override suspend fun createGame(counterId: Long, players: List<PlayerId>, end: CounterEnd): Long =
        database.withWriteTransaction { insertNew(CounterMapper.toDomain(requireCounter(counterId)), players, end) }

    override suspend fun saveDraft(gameId: Long, draft: CounterRoundDraft) = database.withWriteTransaction {
        val game = loadRunning(gameId)
        require(game.players.containsAll(draft.scores.keys)) { "Saisie d'un joueur qui n'est pas en jeu" }
        replaceDraft(gameId, draft)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun addRound(gameId: Long, scores: Map<PlayerId, Int>) = database.withWriteTransaction {
        val game = loadRunning(gameId)
        CounterGameEngine.validate(game.progress.setup, scores)
        val record = CounterRoundRecord(scores)
        writer.insertRound(gameId, game.records.size + 1, record)
        replaceDraft(gameId, CounterRoundDraft.EMPTY)
        saveChanged(game.copy(records = game.records + record))
    }

    override suspend fun replaceLastRound(gameId: Long, scores: Map<PlayerId, Int>) = database.withWriteTransaction {
        val game = load(gameId)
        val last = requireNotNull(game.records.lastOrNull()) { "La partie $gameId n'a aucune manche" }
        CounterGameEngine.validate(game.progress.setup, scores)
        val record = last.copy(scores = scores)
        gameDao.deleteRound(gameId, game.records.size)
        writer.insertRound(gameId, game.records.size, record)
        saveChanged(game.copy(records = game.records.dropLast(1) + record))
    }

    override suspend fun deleteLastRound(gameId: Long) = database.withWriteTransaction {
        val game = load(gameId)
        val last = game.records.size
        require(last > 0) { "La partie $gameId n'a aucune manche" }
        gameDao.deleteRound(gameId, last)
        // Un changement prévu après la manche supprimée ne précède plus aucune manche.
        gameDao.deleteChangesFrom(gameId, last + 1)
        saveChanged(
            game.copy(records = game.records.dropLast(1), changes = game.changes.filter { it.beforeRound <= last }),
        )
    }

    override suspend fun changeEnd(gameId: Long, end: CounterEnd) = database.withWriteTransaction {
        applyEnd(loadRunning(gameId), end)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun finishGame(gameId: Long) = database.withWriteTransaction {
        require(loadRunning(gameId).records.isNotEmpty()) { "La partie $gameId n'a aucune manche" }
        gameDao.setFinish(gameId, timeSource.now(), manually = true)
    }

    override suspend fun resumeGame(gameId: Long, newEnd: CounterEnd?) = database.withWriteTransaction {
        val game = load(gameId)
        require(game.isFinished) { "La partie $gameId est déjà en cours" }
        applyEnd(game, newEnd ?: game.progress.setup.end)
        gameDao.setFinish(gameId, at = null, manually = false)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun touchGame(gameId: Long) = gameDao.touch(gameId, timeSource.now())

    override suspend fun duplicateGame(gameId: Long, newEnd: CounterEnd?): Long = database.withWriteTransaction {
        val game = load(gameId)
        val now = timeSource.now()
        val copyId = writer.insert(
            game.copy(
                createdAt = now,
                lastActivityAt = now,
                finish = null,
                sourceGameId = gameId,
                records = game.records.map { it.copy(inherited = true) },
            ),
        )
        applyEnd(game.copy(id = copyId), newEnd ?: game.progress.setup.end)
        copyId
    }

    /** Remplace la fin prévue pour la prochaine manche ; refusé si la partie s'arrêterait aussitôt. */
    private suspend fun applyEnd(game: CounterSavedGame, end: CounterEnd) {
        val change = CounterGameEditing.change(game, end)
        gameDao.deleteChangesFrom(game.id, game.records.size + 1)
        change?.let { writer.insertChange(game.id, it) }
    }

    private suspend fun insertNew(counter: Counter, players: List<PlayerId>, end: CounterEnd): Long {
        val game = CounterSavedGame(0, timeSource.now(), counter, players, end, records = emptyList(), finish = null)
        // Rejouer la partie vérifie ses joueurs.
        check(!game.progress.isOver) { "Partie terminée avant de commencer" }
        return writer.insert(game)
    }

    private suspend fun replaceDraft(gameId: Long, draft: CounterRoundDraft) = counterDao.replaceDraft(
        gameId,
        draft.scores.map { (player, points) -> CounterDraftScoreEntity(gameId, player.value, points) },
    )

    private suspend fun load(gameId: Long): CounterSavedGame =
        CounterMapper.toDomain(requireNotNull(counterDao.get(gameId)) { "Partie $gameId introuvable" })

    private suspend fun loadRunning(gameId: Long): CounterSavedGame =
        load(gameId).also { require(!it.isFinished) { "La partie $gameId est terminée" } }

    /** Enregistre l'utilisation et l'état de fin de la partie, d'après les manches de [updated]. */
    private suspend fun saveChanged(updated: CounterSavedGame) {
        val now = timeSource.now()
        gameDao.touch(updated.id, now)
        val finish = CounterGameLifecycle.finishAfterChange(updated.progress, updated.finish, now)
        if (finish != updated.finish) gameDao.setFinish(updated.id, finish?.at, finish?.manual ?: false)
    }

    private suspend fun requireCounter(counterId: Long) =
        requireNotNull(counterDao.getCounter(counterId)) { "Compteur $counterId introuvable" }

    private fun requireIcon(counter: Counter) =
        require(PlayerIcons.find(counter.icon) != null) { "Icône inconnue : ${counter.icon}" }

    /** [renamed] : compteur modifié, qui peut garder son propre nom (changer une majuscule), même réservé depuis. */
    private suspend fun nameError(name: String, renamed: Long?): CounterNameError? {
        val cleaned = PlayerNames.clean(name)
        val owner = counterDao.findByKey(PlayerNames.key(cleaned))
        return when {
            cleaned.isEmpty() -> CounterNameError.Blank()
            owner != null && owner.id == renamed -> null
            CounterNames.isReserved(cleaned) -> CounterNameError.AlreadyUsed(cleaned)
            owner != null -> CounterNameError.AlreadyUsed(owner.name)
            else -> null
        }
    }
}
