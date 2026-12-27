package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.PlayerNameError
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.yield

/** Faux dépôt en mémoire. */
class FakePlayerRepository(initial: List<Player> = emptyList(), counts: Map<PlayerId, Int> = emptyMap()) :
    PlayerRepository {
    val players = MutableStateFlow(initial)

    /** Fait échouer tous les enregistrements. */
    var failing = false
    private val gameCounts = MutableStateFlow(counts)

    override fun observePlayers(): Flow<List<Player>> = players

    override fun observeGameCounts(): Flow<Map<PlayerId, Int>> = gameCounts

    override suspend fun addPlayer(name: String, icon: String?): Result<Player> {
        check(!failing) { "Enregistrement refusé par le test" }
        yield()
        nameError(name, null)?.let { return Result.failure(it) }
        val player = Player(PlayerId(players.value.size + 1L), name, icon ?: "fox")
        players.value += player
        return Result.success(player)
    }

    override suspend fun updatePlayer(playerId: PlayerId, name: String, icon: String): Result<Unit> {
        check(!failing) { "Enregistrement refusé par le test" }
        nameError(name, playerId)?.let { return Result.failure(it) }
        players.value = players.value.map { if (it.id == playerId) Player(playerId, name, icon) else it }
        return Result.success(Unit)
    }

    override suspend fun deletePlayer(playerId: PlayerId): Boolean {
        check(!failing) { "Enregistrement refusé par le test" }
        if ((gameCounts.value[playerId] ?: 0) > 0) return false
        players.value = players.value.filter { it.id != playerId }
        return true
    }

    private fun nameError(name: String, renamed: PlayerId?): PlayerNameError? = when {
        name.isBlank() -> PlayerNameError.Blank()
        players.value.any { it.id != renamed && it.name.equals(name, true) } -> PlayerNameError.AlreadyUsed(name)
        else -> null
    }
}
