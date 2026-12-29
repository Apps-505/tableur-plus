package com.leclaude.tableurplus.domain.papayoo.fixtures

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import kotlin.random.Random

private val SWITCH = listOf(false, true)

private val BETS = listOf(null, PapayooBetPenalty.EqualToBet, PapayooBetPenalty.Fixed(0), PapayooBetPenalty.Fixed(20))

private val ROTATIONS = listOf(
    null,
    PapayooPassRotation.LeftRight(),
    PapayooPassRotation.LeftRight(withNoPassRound = true),
    PapayooPassRotation.Progressive,
)

private val REVENGES = listOf(null, 20, 35)

/** Toutes les combinaisons de variantes, avec les réglages qui changent le calcul. */
val ALL_PAPAYOO_VARIANTS: List<PapayooVariants> = SWITCH.flatMap { grandSlam ->
    SWITCH.flatMap { payooOne ->
        SWITCH.flatMap { exactScore ->
            val switches = PapayooVariants(grandSlam = grandSlam, payooOneBonus = payooOne, exactScore = exactScore)
            BETS.map { penalty -> switches.copy(bet = penalty?.let(::PapayooBetVariant)) }
        }
    }
}.flatMap { variants -> ROTATIONS.map { variants.copy(passRotation = it) } }
    .flatMap { variants -> REVENGES.map { points -> variants.copy(revenge = points?.let(::PapayooRevengeVariant)) } }

/** De 3 à 8 joueurs, dans un ordre quelconque. */
fun randomPapayooPlayers(random: Random): List<PlayerId> =
    (1L..8L).map(::PlayerId).shuffled(random).take(random.nextInt(3, 9))

/**
 * Manche possible avec les vraies cartes, et avec tout ce que les variantes peuvent demander. Une fois sur huit un
 * joueur ramasse tout ; un pari sur deux est juste.
 */
fun randomPapayooRound(random: Random, players: List<PlayerId>): PapayooRoundInput {
    val takers = when (random.nextInt(8)) {
        0 -> listOf(players.random(random))
        1, 2 -> players.shuffled(random).take(2)
        else -> players
    }
    val payoos = (1..20).associateWith { takers.random(random) }
    val papayooHolder = takers.random(random)
    val points = players.associateWith { player ->
        payoos.filterValues { it == player }.keys.sum() + if (player == papayooHolder) 40 else 0
    }
    return PapayooRoundInput(
        trickPoints = points,
        papayooHolder = papayooHolder,
        payooOneHolder = payoos.getValue(1),
        bets = players.filter { random.nextInt(3) == 0 }.associateWith { player ->
            if (random.nextBoolean()) points.getValue(player) else random.nextInt(251)
        },
        papayooGiver = players.random(random),
    )
}

/** La même manche, sans ce que [variants] ne demande pas. */
fun PapayooRoundInput.askedBy(variants: PapayooVariants): PapayooRoundInput = copy(
    payooOneHolder = payooOneHolder.takeIf { variants.payooOneBonus },
    bets = if (variants.bet == null) emptyMap() else bets,
    papayooGiver = papayooGiver.takeIf { variants.revenge != null },
)
