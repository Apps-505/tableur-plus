package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder

/** Place d'un joueur au classement ; plusieurs joueurs peuvent partager une place. */
data class SkullKingRankedPlayer(val player: PlayerId, val total: Int, val place: Int)

/** Classement du plus grand au plus petit score. */
object SkullKingRanking {
    /** Pour le code commun aux jeux ; [of] en est la règle complète. */
    val ORDER = ScoreOrder.HIGHEST_WINS

    /** Les ex æquo partagent leur place et la suivante est sautée (1, 1, 3). */
    fun of(totals: Map<PlayerId, Int>): List<SkullKingRankedPlayer> = totals.entries
        .sortedByDescending { it.value }
        .map { (player, total) ->
            SkullKingRankedPlayer(player, total, place = 1 + totals.values.count { it > total })
        }
}
