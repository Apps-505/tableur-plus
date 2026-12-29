package com.leclaude.tableurplus.feature.papayoo.setup

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariant
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.variant_bet
import com.leclaude.tableurplus.resources.variant_exact_score
import com.leclaude.tableurplus.resources.variant_grand_slam
import com.leclaude.tableurplus.resources.variant_payoo_one
import com.leclaude.tableurplus.resources.variant_revenge
import com.leclaude.tableurplus.resources.variant_rotation
import org.jetbrains.compose.resources.stringResource

/** Nom court d'une variante. */
@Composable
internal fun papayooVariantLabel(variant: PapayooVariant): String = stringResource(
    when (variant) {
        PapayooVariant.GRAND_SLAM -> Res.string.variant_grand_slam
        PapayooVariant.PAYOO_ONE -> Res.string.variant_payoo_one
        PapayooVariant.BET -> Res.string.variant_bet
        PapayooVariant.ROTATION -> Res.string.variant_rotation
        PapayooVariant.EXACT_SCORE -> Res.string.variant_exact_score
        PapayooVariant.REVENGE -> Res.string.variant_revenge
    },
)
