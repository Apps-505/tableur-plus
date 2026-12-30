package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterNames
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.rules.CounterGameEditing
import com.leclaude.tableurplus.domain.counter.rules.CounterGameEngine
import com.leclaude.tableurplus.domain.counter.rules.CounterRoundRecord
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.CounterNameError
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.CounterUse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Faux dépôt en mémoire, avec les mêmes règles du domaine que le vrai. */
@Suppress("TooManyFunctions") // Une fonction par opération de l'interface.
class FakeCounterRepository(
    initialCounters: List<CounterUse> = emptyList(),
    initialGames: List<CounterSavedGame> = emptyList(),
) : CounterRepository {
    val counters = MutableStateFlow(initialCounters)
    val games = MutableStateFlow(initialGames)

    /** Attente avant de garder une saisie : enregistrement lent. */
    var beforeDraft: suspend () -> Unit = {}

    /** Fait échouer tous les enregistrements. */
    var failing = false

    override fun observeCounters(): Flow<List<CounterUse>> = counters

    override suspend fun createCounter(counter: Counter): Result<Long> {
        checkWorking()
        nameError(counter)?.let { return Result.failure(it) }
        val id = counters.value.size + 1L
        counters.value += CounterUse(counter.copy(id = id), games = 0)
        return Result.success(id)
    }

    override suspend fun updateCounter(counter: Counter): Result<Unit> {
        checkWorking()
        nameError(counter)?.let { return Result.failure(it) }
        counters.value = counters.value.map { if (it.counter.id == counter.id) it.copy(counter = counter) else it }
        return Result.success(Unit)
    }

    override suspend fun deleteCounter(counterId: Long): Boolean {
        checkWorking()
        if (counters.value.any { it.counter.id == counterId && it.games > 0 }) return false
        counters.value = counters.value.filter { it.counter.id != counterId }
        return true
    }

    override fun observeGames(): Flow<List<CounterSavedGame>> = games

    override fun observeGame(gameId: Long): Flow<CounterSavedGame?> =
        games.map { list -> list.firstOrNull { it.id == gameId } }

    override suspend fun createGame(counterId: Long, players: List<PlayerId>, end: CounterEnd): Long {
        checkWorking()
        val id = (games.value.maxOfOrNull { it.id } ?: 0) + 1
        val counter = counters.value.first { it.counter.id == counterId }.counter
        games.value += CounterSavedGame(id, createdAt = id, counter, players, end, records = emptyList(), finish = null)
        return id
    }

    override suspend fun saveDraft(gameId: Long, draft: CounterRoundDraft) {
        beforeDraft()
        update(gameId) { it.copy(draft = draft) }
    }

    override suspend fun addRound(gameId: Long, scores: Map<PlayerId, Int>) = update(gameId) {
        CounterGameEngine.validate(it.progress.setup, scores)
        it.copy(records = it.records + CounterRoundRecord(scores), draft = CounterRoundDraft.EMPTY)
    }

    override suspend fun replaceLastRound(gameId: Long, scores: Map<PlayerId, Int>) = update(gameId) {
        CounterGameEngine.validate(it.progress.setup, scores)
        it.copy(records = it.records.dropLast(1) + it.records.last().copy(scores = scores))
    }

    override suspend fun deleteLastRound(gameId: Long) = update(gameId) { it.copy(records = it.records.dropLast(1)) }

    override suspend fun changeEnd(gameId: Long, end: CounterEnd) = update(gameId) { it.withEnd(end) }

    override suspend fun finishGame(gameId: Long) =
        update(gameId) { it.copy(finish = CounterFinishState(at = 1, manual = true)) }

    override suspend fun resumeGame(gameId: Long, newEnd: CounterEnd?) = update(gameId) { it.reopened(newEnd) }

    override suspend fun touchGame(gameId: Long): Unit = unused()

    override suspend fun duplicateGame(gameId: Long, newEnd: CounterEnd?): Long {
        checkWorking()
        val copyId = games.value.maxOf { it.id } + 1
        games.value += games.value.first { it.id == gameId }.reopened(newEnd).copy(id = copyId, sourceGameId = gameId)
        return copyId
    }

    private fun CounterSavedGame.reopened(newEnd: CounterEnd?) =
        withEnd(newEnd ?: progress.setup.end).copy(finish = null)

    private fun CounterSavedGame.withEnd(end: CounterEnd) = copy(
        changes = changes.filter { it.beforeRound <= records.size } +
            listOfNotNull(CounterGameEditing.change(this, end)),
    )

    private fun nameError(counter: Counter): CounterNameError? = when {
        counter.name.isBlank() -> CounterNameError.Blank()

        counters.value.any { it.counter.id == counter.id && it.counter.name.equals(counter.name, true) } -> null

        CounterNames.isReserved(counter.name) ||
            counters.value.any { it.counter.id != counter.id && it.counter.name.equals(counter.name, true) } ->
            CounterNameError.AlreadyUsed(counter.name)

        else -> null
    }

    private fun update(gameId: Long, change: (CounterSavedGame) -> CounterSavedGame) {
        checkWorking()
        games.value = games.value.map { if (it.id == gameId) change(it) else it }
    }

    private fun checkWorking() = check(!failing) { "Enregistrement refusé par le test" }

    private fun unused(): Nothing = throw UnsupportedOperationException("Non utilisé dans ces tests")
}
