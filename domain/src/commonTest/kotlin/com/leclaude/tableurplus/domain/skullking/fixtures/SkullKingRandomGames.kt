package com.leclaude.tableurplus.domain.skullking.fixtures

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import kotlin.random.Random

private val SWITCH = listOf(false, true)

/** Toutes les combinaisons de variantes. */
val SKULL_KING_VARIANTS: List<SkullKingVariants> = SWITCH.flatMap { keptBonus ->
    SWITCH.flatMap { kraken ->
        SWITCH.flatMap { whiteWhale -> SWITCH.map { SkullKingVariants(keptBonus, kraken, whiteWhale, loot = it) } }
    }
}

fun randomSkullKingPlayers(random: Random, count: Int): List<PlayerId> =
    (1L..8L).map(::PlayerId).shuffled(random).take(count)

/**
 * Manche à [cards] cartes, possible ou non : le plus souvent, les plis distribués entre les joueurs font le compte à un
 * ou deux près, une mise sur deux est réussie et un joueur sur deux a un bonus.
 */
fun randomSkullKingRound(random: Random, players: List<PlayerId>, cards: Int): SkullKingRoundInput {
    val lost = random.nextInt(3)
    val tricks = players.associateWith { 0 }.toMutableMap()
    repeat((cards - lost).coerceAtLeast(0)) { players.random(random).let { tricks[it] = tricks.getValue(it) + 1 } }
    val lines = tricks.mapValues { (_, won) ->
        SkullKingPlayerRound(
            bid = if (random.nextBoolean()) won else random.nextInt(cards + 1),
            tricks = won,
            bonus = if (random.nextBoolean()) 0 else listOf(5, 10, 20, 40, 60, 240, 250, 280, 290).random(random),
        )
    }
    return SkullKingRoundInput(lines, krakenTrick = random.nextInt(3) == 0, whaleTrick = random.nextInt(3) == 0)
}
