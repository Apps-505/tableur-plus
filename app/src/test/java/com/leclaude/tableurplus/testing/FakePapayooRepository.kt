package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.data.repository.PapayooRepository
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.rules.GameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.GameEditing
import com.leclaude.tableurplus.domain.papayoo.rules.GameLifecycle
import com.leclaude.tableurplus.domain.papayoo.rules.GameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.RoundRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Faux dépôt en mémoire : parties créées, saisie du début de manche, ajout et correction de manches. */
class FakePapayooRepository(initialGames: List<PapayooSavedGame> = emptyList()) : PapayooRepository {
    val games = MutableStateFlow(initialGames)
    val created = mutableListOf<CreatedGame>()
    val drafts = mutableMapOf<Long, PapayooRoundDraft>()

    override fun observeGames(): Flow<List<PapayooSavedGame>> = games

    override fun observeGame(gameId: Long): Flow<PapayooSavedGame?> = games.map { list ->
        list.firstOrNull { it.id == gameId }
    }

    override suspend fun createGame(setup: GameSetup, target: Int): Long {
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
            records = game.records + RoundRecord(input, game.target),
            draft = PapayooRoundDraft.EMPTY,
            entry = PapayooEntryDraft.EMPTY,
        )
    }

    override suspend fun replaceLastRound(gameId: Long, input: PapayooRoundInput) = update(gameId) { game ->
        game.copy(records = game.records.dropLast(1) + game.records.last().copy(input = input))
    }

    override suspend fun editGame(gameId: Long, edit: GameEdit) = update(gameId) { game ->
        val next = game.records.size + 1
        game.copy(
            changes = game.changes.filter { it.beforeRound != next } + listOfNotNull(GameEditing.change(edit, game)),
            target = edit.target,
            draft = GameEditing.draftAfter(edit, game),
            entry = GameEditing.entryAfter(edit, game),
        )
    }

    override suspend fun touchGame(gameId: Long) = unsupported()

    override suspend fun deleteLastRound(gameId: Long) = unsupported()

    override suspend fun finishGame(gameId: Long) = unsupported()

    override suspend fun resumeGame(gameId: Long, newTarget: Int?) = update(gameId) { game ->
        game.copy(target = GameLifecycle.targetForResume(game.progress, newTarget), finish = null)
    }

    override suspend fun duplicateGame(gameId: Long, newTarget: Int?): Long {
        val game = games.value.first { it.id == gameId }
        val copy = game.copy(
            id = (games.value.maxOfOrNull { it.id } ?: 0) + 1,
            createdAt = game.createdAt + 1,
            target = GameLifecycle.targetForResume(game.progress, newTarget),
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
        games.value = games.value.map { if (it.id == gameId) change(it) else it }
    }

    private fun unsupported(): Nothing = throw UnsupportedOperationException("Non utilisé dans ces tests")
}

data class CreatedGame(val setup: GameSetup, val target: Int)
