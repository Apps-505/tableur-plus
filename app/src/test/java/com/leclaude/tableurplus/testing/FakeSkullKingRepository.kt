package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.repository.SkullKingRepository
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameLifecycle
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundScorer
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Faux dépôt en mémoire, avec les mêmes règles du domaine que le vrai. */
@Suppress("TooManyFunctions") // Une fonction par opération de l'interface.
class FakeSkullKingRepository(initialGames: List<SkullKingSavedGame> = emptyList()) : SkullKingRepository {
    val games = MutableStateFlow(initialGames)

    /** Attente avant de garder une saisie : enregistrement lent. */
    var beforeDraft: suspend () -> Unit = {}

    /** Fait échouer tous les enregistrements. */
    var failing = false

    override fun observeGames(): Flow<List<SkullKingSavedGame>> = games

    override fun observeGame(gameId: Long): Flow<SkullKingSavedGame?> =
        games.map { list -> list.firstOrNull { it.id == gameId } }

    override suspend fun createGame(setup: SkullKingGameSetup): Long {
        checkWorking()
        val id = (games.value.maxOfOrNull { it.id } ?: 0) + 1
        games.value += SkullKingSavedGame(id, createdAt = id, setup, records = emptyList(), finish = null)
        return id
    }

    override suspend fun saveDraft(gameId: Long, draft: SkullKingRoundDraft) {
        beforeDraft()
        update(gameId) {
            val cards = it.progress.nextDeal.cards
            require((draft.bids.values + draft.tricks.values).all { value -> value in 0..cards })
            it.copy(draft = draft)
        }
    }

    override suspend fun addRound(gameId: Long, input: SkullKingRoundInput) = update(gameId) {
        val cards = it.progress.nextDeal.cards
        check(input, it, cards)
        val records = it.records + SkullKingRoundRecord(cards, input)
        it.copy(records = records, draft = SkullKingRoundDraft.EMPTY).refreshed()
    }

    override suspend fun replaceLastRound(gameId: Long, input: SkullKingRoundInput) = update(gameId) {
        val last = it.records.last()
        check(input, it, last.cards)
        it.copy(records = it.records.dropLast(1) + last.copy(input = input)).refreshed()
    }

    override suspend fun deleteLastRound(gameId: Long) = update(gameId) {
        val records = it.records.dropLast(1)
        val roundCount = SkullKingGameLifecycle.roundCountAfterDeletion(it.roundCount, records.size)
        it.copy(records = records, roundCount = roundCount, draft = SkullKingRoundDraft.EMPTY).refreshed()
    }

    override suspend fun finishGame(gameId: Long) =
        update(gameId) { it.copy(finish = SkullKingFinishState(at = 1, manual = true)) }

    override suspend fun resumeGame(gameId: Long) = update(gameId) { it.reopened() }

    override suspend fun touchGame(gameId: Long): Unit = throw UnsupportedOperationException("Non utilisé")

    override suspend fun duplicateGame(gameId: Long): Long {
        checkWorking()
        val copyId = games.value.maxOf { it.id } + 1
        games.value += games.value.first { it.id == gameId }.reopened().copy(id = copyId, sourceGameId = gameId)
        return copyId
    }

    private fun check(input: SkullKingRoundInput, game: SkullKingSavedGame, cards: Int) =
        require(SkullKingRoundScorer.validate(input, game.setup, cards).isEmpty()) { "Manche invalide" }

    private fun SkullKingSavedGame.refreshed() =
        copy(finish = SkullKingGameLifecycle.finishAfterChange(progress, finish, now = 1))

    private fun SkullKingSavedGame.reopened() =
        copy(finish = null, roundCount = SkullKingGameLifecycle.roundCountToContinue(progress))

    private fun update(gameId: Long, change: (SkullKingSavedGame) -> SkullKingSavedGame) {
        checkWorking()
        games.value = games.value.map { if (it.id == gameId) change(it) else it }
    }

    private fun checkWorking() = check(!failing) { "Enregistrement refusé par le test" }
}
