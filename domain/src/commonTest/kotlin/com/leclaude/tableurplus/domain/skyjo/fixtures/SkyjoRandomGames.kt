package com.leclaude.tableurplus.domain.skyjo.fixtures

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameLimits
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import kotlin.random.Random

private val SWITCH = listOf(false, true)

/** Toutes les combinaisons des variantes comptées par l'appli, avec chaque bonus de palier. */
val COUNTED_SKYJO_VARIANTS: List<SkyjoVariants> = SWITCH.flatMap { closingBonus ->
    SWITCH.flatMap { rescue ->
        SWITCH.flatMap { survival ->
            SWITCH.map { rescueKit ->
                SkyjoVariants(
                    closingBonus = closingBonus,
                    rescue = rescue,
                    survival = survival,
                    rescueKit = rescueKit,
                )
            }
        }
    }
}.flatMap { variants -> (SkyjoVariants.MILESTONE_BONUSES + null).map { variants.copy(milestoneBonus = it) } }

/** Fins de partie : limites, avec ou sans nombre maximum de manches, et nombre de manches seul. */
val SKYJO_ENDS = listOf(
    SkyjoGameEnd.PointLimit(100),
    SkyjoGameEnd.PointLimit(110, maxRounds = 6),
    SkyjoGameEnd.PointLimit(150),
    SkyjoGameEnd.RoundCount(5),
)

/** De 2 à 8 joueurs, dans un ordre quelconque. */
fun randomSkyjoPlayers(random: Random): List<PlayerId> =
    (1L..8L).map(::PlayerId).shuffled(random).take(random.nextInt(2, 9))

/**
 * Manche possible pour les joueurs de [totals]. Une fois sur deux, un joueur vise un total qui déclenche une règle : la
 * limite, un palier, ou les mêmes avant Coup double. Une fois sur deux, le fermeur a le plus petit score.
 */
fun randomSkyjoRound(random: Random, totals: Map<PlayerId, Int>, limit: Int?): SkyjoRoundInput {
    val scores = totals.mapValues { (_, total) ->
        val aimed = when (random.nextInt(4)) {
            0 -> (limit ?: 100) - total
            1 -> 25 * random.nextInt(1, 5) - total
            else -> random.nextInt(-10, 45)
        }
        val beforeBonus = if (random.nextInt(5) == 0) 5 else 0
        (aimed + beforeBonus).coerceIn(SkyjoGameLimits.ROUND_SCORE)
    }
    val lowest = scores.minBy { it.value }.key
    return SkyjoRoundInput(scores, closer = if (random.nextBoolean()) lowest else scores.keys.random(random))
}
