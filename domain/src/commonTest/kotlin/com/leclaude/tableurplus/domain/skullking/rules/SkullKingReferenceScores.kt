package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants

/**
 * Calcul de référence du Skull King : docs/REGLES.md, § 12, réécrit ici sans jamais appeler le moteur, pour les
 * comparer. En cas d'écart, relire les règles pour savoir lequel est faux ; ne pas aligner l'un sur l'autre sans cela.
 */
class SkullKingReferenceScores(private val variants: SkullKingVariants, private val playerCount: Int) {

    fun cards(round: Int): Int = when {
        round <= 8 -> round
        playerCount == 8 -> 8
        round == 9 -> 9
        else -> 10
    }

    /** Vrai si la manche peut être enregistrée. */
    fun accepts(input: SkullKingRoundInput, cards: Int): Boolean =
        input.players.values.all { it.bid in 0..cards && it.tricks in 0..cards && it.bonus in bonuses(it) } &&
            hasRightTricks(input, cards)

    private fun hasRightTricks(input: SkullKingRoundInput, cards: Int): Boolean {
        val won = input.players.values.sumOf { it.tricks }
        val lost = (if (input.krakenTrick) 1 else 0) + (if (input.whaleTrick) 1 else 0)
        return if (playerCount == 2) {
            lost == 0 && won <= cards
        } else {
            (variants.kraken || !input.krakenTrick) && (variants.whiteWhale || !input.whaleTrick) && won + lost == cards
        }
    }

    /** Bonus des cartes prises, puis butin de zéro, une ou deux alliances si la mise est réussie. */
    private fun bonuses(line: SkullKingPlayerRound): Set<Int> {
        val made = line.bid == line.tricks
        val captures = if (line.tricks > 0 && (made || variants.keptBonus)) (0..240 step 10).toSet() else setOf(0)
        val loots = if (made && variants.loot) listOf(0, 20, 40) else listOf(0)
        return captures.flatMap { capture -> loots.map { capture + it } }.toSet()
    }

    fun scores(input: SkullKingRoundInput, cards: Int): Map<PlayerId, Int> = input.players.mapValues { (_, line) ->
        val made = line.bid == line.tricks
        val points = when {
            line.bid == 0 && made -> 10 * cards
            line.bid == 0 -> -10 * cards
            made -> 20 * line.bid
            line.tricks > line.bid -> -10 * (line.tricks - line.bid)
            else -> -10 * (line.bid - line.tricks)
        }
        points + line.bonus
    }
}
