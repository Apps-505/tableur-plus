package com.leclaude.tableurplus.feature.papayoo.setup

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.variant_bet
import com.leclaude.tableurplus.resources.variant_exact_score
import com.leclaude.tableurplus.resources.variant_grand_slam
import com.leclaude.tableurplus.resources.variant_payoo_one
import com.leclaude.tableurplus.resources.variant_revenge
import com.leclaude.tableurplus.resources.variant_rotation
import org.jetbrains.compose.resources.stringResource

/** Variantes nommées dans un résumé, dans cet ordre. */
enum class PapayooVariantTag {
    GRAND_SLAM,
    PAYOO_ONE,
    BET,
    ROTATION,
    EXACT_SCORE,
    REVENGE,
    ;

    companion object {
        /** Variantes actives, dans l'ordre d'affichage. */
        fun of(variants: PapayooVariants): List<PapayooVariantTag> = buildList {
            if (variants.grandSlam) add(GRAND_SLAM)
            if (variants.payooOneBonus) add(PAYOO_ONE)
            if (variants.bet != null) add(BET)
            if (variants.passRotation != null) add(ROTATION)
            if (variants.exactScore) add(EXACT_SCORE)
            if (variants.revenge != null) add(REVENGE)
        }
    }
}

/** Nom court d'une variante. */
@Composable
internal fun papayooVariantLabel(tag: PapayooVariantTag): String = stringResource(
    when (tag) {
        PapayooVariantTag.GRAND_SLAM -> Res.string.variant_grand_slam
        PapayooVariantTag.PAYOO_ONE -> Res.string.variant_payoo_one
        PapayooVariantTag.BET -> Res.string.variant_bet
        PapayooVariantTag.ROTATION -> Res.string.variant_rotation
        PapayooVariantTag.EXACT_SCORE -> Res.string.variant_exact_score
        PapayooVariantTag.REVENGE -> Res.string.variant_revenge
    },
)
