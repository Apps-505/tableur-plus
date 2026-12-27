package com.leclaude.tableurplus.feature.papayoo.game

import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDealRules
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooPassPlanner
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.feature.papayoo.round.PapayooPassDirection

/** Règles à rappeler : celles de la prochaine manche, comme à l'écran du début de manche. */
data class PapayooRulesUi(
    val target: Int,
    val nextRound: Int,
    val cardsToPass: Int,
    val direction: PapayooPassDirection,
    val variants: PapayooVariants,
) {
    companion object {
        fun of(game: PapayooSavedGame): PapayooRulesUi {
            val next = game.progress.nextRound
            val playerCount = next.players.size
            val rotation = next.variants.passRotation
            return PapayooRulesUi(
                target = game.target,
                nextRound = next.number,
                cardsToPass = PapayooDealRules.cardsToPass(playerCount),
                direction = PapayooPassDirection.of(
                    PapayooPassPlanner.seatOffset(next.passRound, playerCount, rotation),
                    playerCount,
                    rotation,
                ),
                variants = next.variants,
            )
        }
    }
}
