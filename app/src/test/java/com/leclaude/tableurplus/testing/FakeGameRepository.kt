package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.data.repository.GameRepository
import kotlin.Long

/** Faux dépôt qui note les parties supprimées. */
class FakeGameRepository : GameRepository {
    val deleted = mutableListOf<Long>()

    override suspend fun deleteGame(gameId: Long) {
        deleted += gameId
    }
}
