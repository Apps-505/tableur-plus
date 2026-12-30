package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder

/** Place d'un joueur au classement ; plusieurs joueurs peuvent partager une place. */
data class SkyjoRankedPlayer(val player: PlayerId, val total: Int, val place: Int)

object SkyjoRanking {
    /** Pour le code commun aux jeux ; [of] en est la règle complète. */
    val ORDER = ScoreOrder.LOWEST_WINS

    /**
     * Joueurs en jeu d'abord, puis éliminés du dernier au premier sorti ([eliminations] : manche de sortie) ; ensuite,
     * le plus petit total devant. Les ex æquo partagent leur place et la suivante est sautée (1, 1, 3).
     */
    fun of(totals: Map<PlayerId, Int>, eliminations: Map<PlayerId, Int> = emptyMap()): List<SkyjoRankedPlayer> {
        val order = compareByDescending<PlayerId> { eliminations[it] ?: Int.MAX_VALUE }.thenBy { totals.getValue(it) }
        return totals.keys.sortedWith(order).map { player ->
            SkyjoRankedPlayer(
                player,
                totals.getValue(player),
                place = 1 + totals.keys.count { order.compare(it, player) < 0 },
            )
        }
    }
}
