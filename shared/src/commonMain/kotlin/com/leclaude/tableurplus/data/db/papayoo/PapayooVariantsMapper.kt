package com.leclaude.tableurplus.data.db.papayoo

import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants

/**
 * Conversion des variantes du domaine en colonnes, et inversement.
 * Les codes texte sont figés : les changer demande une migration.
 */
object PapayooVariantsMapper {
    const val PENALTY_EQUAL_TO_BET = "EQUAL_TO_BET"
    const val PENALTY_FIXED = "FIXED"
    const val ROTATION_LEFT_RIGHT = "LEFT_RIGHT"
    const val ROTATION_PROGRESSIVE = "PROGRESSIVE"

    fun toColumns(variants: PapayooVariants): PapayooVariantsColumns {
        val penalty = variants.bet?.missPenalty
        val rotation = variants.passRotation
        return PapayooVariantsColumns(
            grandSlam = variants.grandSlam,
            payooOneBonus = variants.payooOneBonus,
            betPenalty = when (penalty) {
                null -> null
                PapayooBetPenalty.EqualToBet -> PENALTY_EQUAL_TO_BET
                is PapayooBetPenalty.Fixed -> PENALTY_FIXED
            },
            betPenaltyPoints = (penalty as? PapayooBetPenalty.Fixed)?.points,
            passRotation = when (rotation) {
                null -> null
                is PapayooPassRotation.LeftRight -> ROTATION_LEFT_RIGHT
                PapayooPassRotation.Progressive -> ROTATION_PROGRESSIVE
            },
            passNoPassRound = (rotation as? PapayooPassRotation.LeftRight)?.withNoPassRound ?: false,
            exactScore = variants.exactScore,
            revengePoints = variants.revenge?.points,
        )
    }

    fun toDomain(columns: PapayooVariantsColumns): PapayooVariants = PapayooVariants(
        grandSlam = columns.grandSlam,
        payooOneBonus = columns.payooOneBonus,
        bet = when (columns.betPenalty) {
            null -> null

            PENALTY_EQUAL_TO_BET -> PapayooBetVariant(PapayooBetPenalty.EqualToBet)

            PENALTY_FIXED -> PapayooBetVariant(
                PapayooBetPenalty.Fixed(columns.betPenaltyPoints ?: PapayooBetPenalty.Fixed.DEFAULT_POINTS),
            )

            else -> error("Pénalité de pari inconnue : ${columns.betPenalty}")
        },
        passRotation = when (columns.passRotation) {
            null -> null
            ROTATION_LEFT_RIGHT -> PapayooPassRotation.LeftRight(withNoPassRound = columns.passNoPassRound)
            ROTATION_PROGRESSIVE -> PapayooPassRotation.Progressive
            else -> error("Rotation d'écart inconnue : ${columns.passRotation}")
        },
        exactScore = columns.exactScore,
        revenge = columns.revengePoints?.let(::PapayooRevengeVariant),
    )
}
