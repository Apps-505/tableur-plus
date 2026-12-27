package com.leclaude.tableurplus.feature.papayoo.game

import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDealRules
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooPassPlanner
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.feature.papayoo.round.PapayooPassDirection

/**
 * Règles à rappeler : celles de la prochaine manche, donc à jour si la partie a été modifiée.
 *
 * @property nextRound prochaine manche ; null si la partie est terminée.
 * @property direction sens de l'écart ; null si la partie est terminée et que l'écart tournait.
 * @property suitOnesRemoved les quatre « 1 » des couleurs sont retirés (7 ou 8 joueurs).
 */
data class PapayooRulesUi(
    val target: Int,
    val nextRound: Int?,
    val cardsToPass: Int,
    val direction: PapayooPassDirection?,
    val suitOnesRemoved: Boolean,
    val variants: PapayooVariants,
) {
    companion object {
        fun of(game: PapayooSavedGame): PapayooRulesUi {
            val next = game.progress.nextRound
            val playerCount = next.players.size
            val rotation = next.variants.passRotation
            val offset = PapayooPassPlanner.seatOffset(next.passRound, playerCount, rotation)
            return PapayooRulesUi(
                target = game.target,
                nextRound = next.number.takeUnless { game.isFinished },
                cardsToPass = PapayooDealRules.cardsToPass(playerCount),
                direction = PapayooPassDirection.of(offset, playerCount, rotation)
                    .takeUnless { game.isFinished && rotation != null },
                suitOnesRemoved = PapayooDealRules.removesSuitOnes(playerCount),
                variants = next.variants,
            )
        }
    }
}
