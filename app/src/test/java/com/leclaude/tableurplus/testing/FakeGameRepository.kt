package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.repository.GameRepository
import kotlin.Long

/** Faux dépôt qui note les parties supprimées. */
class FakeGameRepository : GameRepository {
    val deleted = mutableListOf<Long>()

    /** Fait échouer les suppressions. */
    var failing = false

    override suspend fun deleteGame(gameId: Long) {
        check(!failing) { "Enregistrement refusé par le test" }
        deleted += gameId
    }
}
