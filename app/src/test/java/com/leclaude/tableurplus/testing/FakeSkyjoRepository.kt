package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.data.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.GameEnd
import com.leclaude.tableurplus.domain.skyjo.model.RoundInput
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.rules.FinishState
import com.leclaude.tableurplus.domain.skyjo.rules.GameEdit
import com.leclaude.tableurplus.domain.skyjo.rules.GameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.RoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEditing
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.Boolean
import kotlin.Long
import kotlin.Suppress
import kotlin.collections.List

/** Faux dépôt en mémoire, avec les mêmes règles du domaine que le vrai. */
@Suppress("TooManyFunctions") // Une fonction par opération de l'interface.
class FakeSkyjoRepository(initialGames: List<SkyjoSavedGame> = emptyList()) : SkyjoRepository {
    val games = MutableStateFlow(initialGames)
    val created = mutableListOf<GameSetup>()

    override fun observeGames(): Flow<List<SkyjoSavedGame>> = games

    override fun observeGame(gameId: Long): Flow<SkyjoSavedGame?> = games.map { list ->
        list.firstOrNull { it.id == gameId }
    }

    override suspend fun createGame(setup: GameSetup): Long {
        created += setup
        return created.size.toLong()
    }

    override suspend fun saveDraft(gameId: Long, draft: SkyjoRoundDraft) = update(gameId) { it.copy(draft = draft) }

    override suspend fun addRound(gameId: Long, input: RoundInput) = update(gameId) {
        it.copy(records = it.records + RoundRecord(input), draft = SkyjoRoundDraft.EMPTY, usedKits = emptySet())
    }

    override suspend fun replaceLastRound(gameId: Long, input: RoundInput) = update(gameId) {
        it.copy(records = it.records.dropLast(1) + it.records.last().copy(input = input))
    }

    override suspend fun deleteLastRound(gameId: Long) = update(gameId) { it.copy(records = it.records.dropLast(1)) }

    override suspend fun setKitUsed(gameId: Long, player: PlayerId, used: Boolean) = update(gameId) {
        it.copy(usedKits = if (used) it.usedKits + player else it.usedKits - player)
    }

    override suspend fun editGame(gameId: Long, edit: GameEdit) = update(gameId) { it.edited(edit) }

    override suspend fun finishGame(gameId: Long) = update(gameId) { it.copy(finish = FinishState(1, manual = true)) }

    override suspend fun resumeGame(gameId: Long, newEnd: GameEnd?) = update(gameId) { it.reopened(newEnd) }

    override suspend fun touchGame(gameId: Long) = throw UnsupportedOperationException("Non utilisé dans ces tests")

    override suspend fun duplicateGame(gameId: Long, newEnd: GameEnd?): Long {
        val copyId = games.value.maxOf { it.id } + 1
        games.value += games.value.first { it.id == gameId }.reopened(newEnd).copy(id = copyId, sourceGameId = gameId)
        return copyId
    }

    private fun SkyjoSavedGame.edited(edit: GameEdit) = copy(
        changes = changes.filter { it.beforeRound <= records.size } +
            listOfNotNull(SkyjoGameEditing.change(edit, this)),
    )

    private fun SkyjoSavedGame.reopened(newEnd: GameEnd?) =
        (newEnd?.let { edited(SkyjoGameEditing.withEnd(this, it)) } ?: this).copy(finish = null)

    private fun update(gameId: Long, change: (SkyjoSavedGame) -> SkyjoSavedGame) {
        games.value = games.value.map { if (it.id == gameId) change(it) else it }
    }
}
