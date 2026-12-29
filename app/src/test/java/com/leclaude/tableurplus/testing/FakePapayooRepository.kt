package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEditing
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameLifecycle
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Faux dépôt en mémoire : parties créées, saisie du début de manche, ajout et correction de manches. */
class FakePapayooRepository(initialGames: List<PapayooSavedGame> = emptyList()) : PapayooRepository {
    val games = MutableStateFlow(initialGames)
    val created = mutableListOf<CreatedGame>()
    val drafts = mutableMapOf<Long, PapayooRoundDraft>()

    /** Fait échouer tous les enregistrements. */
    var failing = false

    override fun observeGames(): Flow<List<PapayooSavedGame>> = games

    override fun observeGame(gameId: Long): Flow<PapayooSavedGame?> = games.map { list ->
        list.firstOrNull { it.id == gameId }
    }

    override suspend fun createGame(setup: PapayooGameSetup, target: Int): Long {
        check(!failing) { "Enregistrement refusé par le test" }
        created += CreatedGame(setup, target)
        return created.size.toLong()
    }

    override suspend fun saveDraft(gameId: Long, draft: PapayooRoundDraft) {
        drafts[gameId] = draft
        update(gameId) { it.copy(draft = draft) }
    }

    override suspend fun saveEntry(gameId: Long, entry: PapayooEntryDraft) = update(gameId) { it.copy(entry = entry) }

    override suspend fun addRound(gameId: Long, input: PapayooRoundInput) = update(gameId) { game ->
        game.copy(
            records = game.records + PapayooRoundRecord(input, game.target),
            draft = PapayooRoundDraft.EMPTY,
            entry = PapayooEntryDraft.EMPTY,
        )
    }

    override suspend fun replaceLastRound(gameId: Long, input: PapayooRoundInput) = update(gameId) { game ->
        game.copy(records = game.records.dropLast(1) + game.records.last().copy(input = input))
    }

    override suspend fun editGame(gameId: Long, edit: PapayooGameEdit) = update(gameId) { game ->
        val next = game.records.size + 1
        game.copy(
            changes =
                game.changes.filter { it.beforeRound != next } + listOfNotNull(PapayooGameEditing.change(edit, game)),
            target = edit.target,
            draft = PapayooGameEditing.draftAfter(edit, game),
            entry = PapayooGameEditing.entryAfter(edit, game),
        )
    }

    override suspend fun touchGame(gameId: Long) = unsupported()

    override suspend fun deleteLastRound(gameId: Long) = update(gameId) { it.copy(records = it.records.dropLast(1)) }

    override suspend fun finishGame(gameId: Long) = unsupported()

    override suspend fun resumeGame(gameId: Long, newTarget: Int?) = update(gameId) { game ->
        game.copy(target = PapayooGameLifecycle.targetForResume(game.progress, newTarget), finish = null)
    }

    override suspend fun duplicateGame(gameId: Long, newTarget: Int?): Long {
        check(!failing) { "Enregistrement refusé par le test" }
        val game = games.value.first { it.id == gameId }
        val copy = game.copy(
            id = (games.value.maxOfOrNull { it.id } ?: 0) + 1,
            createdAt = game.createdAt + 1,
            target = PapayooGameLifecycle.targetForResume(game.progress, newTarget),
            finish = null,
            sourceGameId = gameId,
            records = game.records.map { it.copy(inherited = true) },
            draft = PapayooRoundDraft.EMPTY,
            entry = PapayooEntryDraft.EMPTY,
        )
        games.value = listOf(copy) + games.value
        return copy.id
    }

    private fun update(gameId: Long, change: (PapayooSavedGame) -> PapayooSavedGame) {
        check(!failing) { "Enregistrement refusé par le test" }
        games.value = games.value.map { if (it.id == gameId) change(it) else it }
    }

    private fun unsupported(): Nothing = throw UnsupportedOperationException("Non utilisé dans ces tests")
}

data class CreatedGame(val setup: PapayooGameSetup, val target: Int)
