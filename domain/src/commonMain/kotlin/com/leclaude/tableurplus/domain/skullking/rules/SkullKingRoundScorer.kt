package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import kotlin.math.abs

/** Raison pour laquelle une manche ne peut pas être validée. */
sealed interface SkullKingRoundError {
    /** Un joueur manque, ou n'est pas dans la partie. */
    data object PlayersMismatch : SkullKingRoundError

    data class InvalidBid(val player: PlayerId) : SkullKingRoundError

    data class InvalidTricks(val player: PlayerId) : SkullKingRoundError

    /** Les plis remportés ne font pas le nombre de plis joués. */
    data class WrongTrickTotal(val total: Int, val expected: Int) : SkullKingRoundError

    data class InvalidBonus(val player: PlayerId) : SkullKingRoundError

    /** Pli détruit ou défaussé par une carte qui n'est pas dans la partie. */
    data class LostTrickNotAllowed(val variant: SkullKingVariant) : SkullKingRoundError
}

/** Bonus permis à un joueur : de 0 à [max], par pas de [step]. */
data class SkullKingBonusRange(val max: Int, val step: Int = SkullKingGameLimits.BONUS_STEP) {
    operator fun contains(bonus: Int): Boolean = bonus in 0..max && bonus % step == 0

    companion object {
        val NONE = SkullKingBonusRange(0)
    }
}

/** Score d'un joueur à une manche : [bidScore], points de la mise, et [bonus]. */
data class SkullKingRoundResult(val bidScore: Int, val bonus: Int) {
    val score: Int get() = bidScore + bonus
}

/** Vérifie et calcule le score d'une manche. */
object SkullKingRoundScorer {

    private const val TRICK_POINTS = 20
    private const val MISS_POINTS = 10
    private const val ZERO_BID_POINTS = 10

    /** Liste des erreurs de saisie d'une manche à [cards] cartes ; vide si elle peut être validée. */
    fun validate(input: SkullKingRoundInput, setup: SkullKingGameSetup, cards: Int): List<SkullKingRoundError> {
        if (input.players.keys != setup.players.toSet()) return listOf(SkullKingRoundError.PlayersMismatch)
        return buildList {
            input.players.forEach { (player, line) ->
                if (line.bid !in 0..cards) add(SkullKingRoundError.InvalidBid(player))
                if (line.tricks !in 0..cards) add(SkullKingRoundError.InvalidTricks(player))
                if (line.bonus !in bonusRange(line, setup.variants)) add(SkullKingRoundError.InvalidBonus(player))
            }
            if (input.krakenTrick && SkullKingVariant.KRAKEN !in lostTrickVariants(setup)) {
                add(SkullKingRoundError.LostTrickNotAllowed(SkullKingVariant.KRAKEN))
            }
            if (input.whaleTrick && SkullKingVariant.WHITE_WHALE !in lostTrickVariants(setup)) {
                add(SkullKingRoundError.LostTrickNotAllowed(SkullKingVariant.WHITE_WHALE))
            }
            val total = input.players.values.sumOf { it.tricks }
            val expected = cards - input.lostTricks
            if (total > expected || (total < expected && !hasGhost(setup))) {
                add(SkullKingRoundError.WrongTrickTotal(total, expected))
            }
        }
    }

    /** À 2 joueurs, les plis qui manquent sont ceux du fantôme. */
    fun hasGhost(setup: SkullKingGameSetup): Boolean = setup.players.size == 2

    /**
     * Variantes dont un pli perdu est à signaler. Aucune à 2 joueurs : un pli peut toujours manquer, à cause du
     * fantôme.
     */
    fun lostTrickVariants(setup: SkullKingGameSetup): List<SkullKingVariant> =
        if (hasGhost(setup)) emptyList() else SkullKingVariant.active(setup.variants).filter { it.losesTrick }

    /**
     * Bonus permis à un joueur.
     *
     * Le Butin demande deux mises réussies, même avec « Bonus même si la mise est ratée » : il élargit seulement les
     * bonus d'une mise réussie. Une mise à zéro réussie n'a aucun pli, donc aucun autre bonus.
     */
    fun bonusRange(line: SkullKingPlayerRound, variants: SkullKingVariants): SkullKingBonusRange {
        val loot = if (variants.loot) SkullKingGameLimits.MAX_LOOT_BONUS else 0
        return when {
            line.isMade && line.bid == 0 -> SkullKingBonusRange(loot, step = SkullKingGameLimits.LOOT_BONUS)
            line.isMade -> SkullKingBonusRange(SkullKingGameLimits.MAX_BONUS + loot)
            variants.keptBonus && line.tricks > 0 -> SkullKingBonusRange(SkullKingGameLimits.MAX_BONUS)
            else -> SkullKingBonusRange.NONE
        }
    }

    /** Score d'une manche à [cards] cartes. La saisie doit être valide (voir [validate]). */
    fun score(input: SkullKingRoundInput, cards: Int): Map<PlayerId, SkullKingRoundResult> =
        input.players.mapValues { (_, line) -> SkullKingRoundResult(bidScore(line, cards), line.bonus) }

    private fun bidScore(line: SkullKingPlayerRound, cards: Int): Int {
        // Mise à zéro : seul le nombre de cartes compte, réussie ou non.
        val zeroBid = ZERO_BID_POINTS * cards
        return when {
            line.bid == 0 -> if (line.isMade) zeroBid else -zeroBid
            line.isMade -> TRICK_POINTS * line.tricks
            else -> -MISS_POINTS * abs(line.bid - line.tricks)
        }
    }
}
