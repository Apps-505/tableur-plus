package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEdit
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEditing
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRecord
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
    val created = mutableListOf<SkyjoGameSetup>()

    /** Fait échouer les enregistrements d'une manche ou d'une modification. */
    var failing = false

    override fun observeGames(): Flow<List<SkyjoSavedGame>> = games

    override fun observeGame(gameId: Long): Flow<SkyjoSavedGame?> = games.map { list ->
        list.firstOrNull { it.id == gameId }
    }

    override suspend fun createGame(setup: SkyjoGameSetup): Long {
        created += setup
        return created.size.toLong()
    }

    override suspend fun saveDraft(gameId: Long, draft: SkyjoRoundDraft) = update(gameId) { it.copy(draft = draft) }

    override suspend fun addRound(gameId: Long, input: SkyjoRoundInput) = save(gameId) {
        it.copy(records = it.records + SkyjoRoundRecord(input), draft = SkyjoRoundDraft.EMPTY, usedKits = emptySet())
    }

    override suspend fun replaceLastRound(gameId: Long, input: SkyjoRoundInput) = save(gameId) {
        it.copy(records = it.records.dropLast(1) + it.records.last().copy(input = input))
    }

    override suspend fun deleteLastRound(gameId: Long) = update(gameId) { it.copy(records = it.records.dropLast(1)) }

    override suspend fun setKitUsed(gameId: Long, player: PlayerId, used: Boolean) = update(gameId) {
        it.copy(usedKits = if (used) it.usedKits + player else it.usedKits - player)
    }

    override suspend fun editGame(gameId: Long, edit: SkyjoGameEdit) = save(gameId) { it.edited(edit) }

    override suspend fun finishGame(gameId: Long) =
        update(gameId) { it.copy(finish = SkyjoFinishState(1, manual = true)) }

    override suspend fun resumeGame(gameId: Long, newEnd: SkyjoGameEnd?) = update(gameId) { it.reopened(newEnd) }

    override suspend fun touchGame(gameId: Long) = throw UnsupportedOperationException("Non utilisé dans ces tests")

    override suspend fun duplicateGame(gameId: Long, newEnd: SkyjoGameEnd?): Long {
        val copyId = games.value.maxOf { it.id } + 1
        games.value += games.value.first { it.id == gameId }.reopened(newEnd).copy(id = copyId, sourceGameId = gameId)
        return copyId
    }

    private fun SkyjoSavedGame.edited(edit: SkyjoGameEdit) = copy(
        changes = changes.filter { it.beforeRound <= records.size } +
            listOfNotNull(SkyjoGameEditing.change(edit, this)),
    )

    private fun SkyjoSavedGame.reopened(newEnd: SkyjoGameEnd?) =
        (newEnd?.let { edited(SkyjoGameEditing.withEnd(this, it)) } ?: this).copy(finish = null)

    private fun save(gameId: Long, change: (SkyjoSavedGame) -> SkyjoSavedGame) {
        check(!failing) { "Enregistrement refusé par le test" }
        update(gameId, change)
    }

    private fun update(gameId: Long, change: (SkyjoSavedGame) -> SkyjoSavedGame) {
        games.value = games.value.map { if (it.id == gameId) change(it) else it }
    }
}
