package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder

/** Place d'un joueur au classement ; plusieurs joueurs peuvent partager une place. */
data class PapayooRankedPlayer(val player: PlayerId, val total: Int, val place: Int)

/** Classement du plus petit au plus grand score. */
object PapayooRanking {
    /** Pour le code commun aux jeux ; [of] en est la règle complète. */
    val ORDER = ScoreOrder.LOWEST_WINS

    /**
     * Les ex æquo partagent la même place et la place suivante est sautée
     * (deux premiers ex æquo, puis un troisième).
     */
    fun of(totals: Map<PlayerId, Int>): List<PapayooRankedPlayer> = totals.entries
        .sortedBy { it.value }
        .map { (player, total) ->
            PapayooRankedPlayer(player = player, total = total, place = 1 + totals.values.count { it < total })
        }

    /** Le ou les gagnants : le plus petit score. */
    fun winners(totals: Map<PlayerId, Int>): Set<PlayerId> =
        of(totals).filter { it.place == 1 }.map { it.player }.toSet()
}
