package com.leclaude.tableurplus.domain.counter.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder

/** Place d'un joueur au classement ; plusieurs joueurs peuvent partager une place. */
data class CounterRankedPlayer(val player: PlayerId, val total: Int, val place: Int)

object CounterRanking {
    /** Meilleur total d'abord, selon [order]. Les ex æquo partagent leur place et la suivante est sautée (1, 1, 3). */
    fun of(totals: Map<PlayerId, Int>, order: ScoreOrder): List<CounterRankedPlayer> {
        val bestFirst = order.bestFirst<Int>()
        return totals.entries.sortedWith(compareBy(bestFirst) { it.value }).map { (player, total) ->
            CounterRankedPlayer(player, total, place = 1 + totals.values.count { bestFirst.compare(it, total) < 0 })
        }
    }
}
