package com.leclaude.tableurplus.feature.skullking.setup

import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.variant_kept_bonus
import com.leclaude.tableurplus.resources.variant_kept_bonus_desc
import com.leclaude.tableurplus.resources.variant_kraken
import com.leclaude.tableurplus.resources.variant_kraken_desc
import com.leclaude.tableurplus.resources.variant_loot
import com.leclaude.tableurplus.resources.variant_loot_desc
import com.leclaude.tableurplus.resources.variant_white_whale
import com.leclaude.tableurplus.resources.variant_white_whale_desc
import org.jetbrains.compose.resources.StringResource

/** Nom d'une variante, pour la création d'une partie et le rappel des règles. */
internal fun skullKingVariantTitle(variant: SkullKingVariant): StringResource = when (variant) {
    SkullKingVariant.KEPT_BONUS -> Res.string.variant_kept_bonus
    SkullKingVariant.KRAKEN -> Res.string.variant_kraken
    SkullKingVariant.WHITE_WHALE -> Res.string.variant_white_whale
    SkullKingVariant.LOOT -> Res.string.variant_loot
}

/** Description d'une variante, aux mêmes endroits. */
internal fun skullKingVariantDescription(variant: SkullKingVariant): StringResource = when (variant) {
    SkullKingVariant.KEPT_BONUS -> Res.string.variant_kept_bonus_desc
    SkullKingVariant.KRAKEN -> Res.string.variant_kraken_desc
    SkullKingVariant.WHITE_WHALE -> Res.string.variant_white_whale_desc
    SkullKingVariant.LOOT -> Res.string.variant_loot_desc
}
