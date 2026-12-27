package com.leclaude.tableurplus.data.repository

import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.db.PlayerDao
import com.leclaude.tableurplus.data.db.PlayerEntity
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.repository.PlayerNameError
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DefaultPlayerRepository(private val playerDao: PlayerDao, private val timeSource: TimeSource) :
    PlayerRepository {

    override fun observePlayers(): Flow<List<Player>> = playerDao.observeAll().map { players ->
        players.sortedBy { PlayerNames.sortKey(it.name) }.map { Player(PlayerId(it.id), it.name, it.icon) }
    }

    override suspend fun addPlayer(name: String, icon: String?): Result<Player> {
        val cleaned = PlayerNames.clean(name)
        nameError(cleaned)?.let { return Result.failure(it) }
        val chosen = icon?.takeIf { PlayerIcons.find(it) != null } ?: freeIcon()
        val id = playerDao.insert(
            PlayerEntity(
                name = cleaned,
                nameKey = PlayerNames.key(cleaned),
                createdAt = timeSource.now(),
                icon = chosen,
            ),
        )
        return Result.success(Player(PlayerId(id), cleaned, chosen))
    }

    override suspend fun updatePlayer(playerId: PlayerId, name: String, icon: String): Result<Unit> {
        require(PlayerIcons.find(icon) != null) { "Icône inconnue : $icon" }
        val cleaned = PlayerNames.clean(name)
        nameError(cleaned, renamed = playerId)?.let { return Result.failure(it) }
        playerDao.update(playerId.value, cleaned, PlayerNames.key(cleaned), icon)
        return Result.success(Unit)
    }

    override fun observeGameCounts(): Flow<Map<PlayerId, Int>> =
        playerDao.observeGameCounts().map { counts -> counts.associate { PlayerId(it.playerId) to it.games } }

    override suspend fun deletePlayer(playerId: PlayerId): Boolean = playerDao.deleteUnused(playerId.value) > 0

    /** [renamed] : joueur renommé, qui peut reprendre son propre nom (changer une majuscule). */
    private suspend fun nameError(cleaned: String, renamed: PlayerId? = null): PlayerNameError? {
        if (cleaned.isEmpty()) return PlayerNameError.Blank()
        val owner = playerDao.findByKey(PlayerNames.key(cleaned))
        return if (owner == null || owner.id == renamed?.value) null else PlayerNameError.AlreadyUsed(owner.name)
    }

    private suspend fun freeIcon(): String = PlayerIcons.randomId(playerDao.getAll().map { it.icon })
}
