package com.leclaude.tableurplus.feature.skyjo.setup

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariant
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.variant_closing_bonus
import com.leclaude.tableurplus.resources.variant_closing_bonus_desc
import com.leclaude.tableurplus.resources.variant_double_discard
import com.leclaude.tableurplus.resources.variant_double_discard_desc
import com.leclaude.tableurplus.resources.variant_gambler
import com.leclaude.tableurplus.resources.variant_gambler_desc
import com.leclaude.tableurplus.resources.variant_identical_row
import com.leclaude.tableurplus.resources.variant_identical_row_desc
import com.leclaude.tableurplus.resources.variant_me_first
import com.leclaude.tableurplus.resources.variant_me_first_desc
import com.leclaude.tableurplus.resources.variant_milestones
import com.leclaude.tableurplus.resources.variant_milestones_desc
import com.leclaude.tableurplus.resources.variant_rescue
import com.leclaude.tableurplus.resources.variant_rescue_desc
import com.leclaude.tableurplus.resources.variant_rescue_kit
import com.leclaude.tableurplus.resources.variant_rescue_kit_desc
import com.leclaude.tableurplus.resources.variant_straight
import com.leclaude.tableurplus.resources.variant_straight_desc
import com.leclaude.tableurplus.resources.variant_survival
import com.leclaude.tableurplus.resources.variant_survival_desc
import org.jetbrains.compose.resources.StringResource

/** Nom d'une variante, pour la création d'une partie et le rappel des règles. */
internal fun skyjoVariantTitle(variant: SkyjoVariant): StringResource = when (variant) {
    SkyjoVariant.CLOSING_BONUS -> Res.string.variant_closing_bonus
    SkyjoVariant.RESCUE -> Res.string.variant_rescue
    SkyjoVariant.MILESTONES -> Res.string.variant_milestones
    SkyjoVariant.SURVIVAL -> Res.string.variant_survival
    SkyjoVariant.RESCUE_KIT -> Res.string.variant_rescue_kit
    SkyjoVariant.IDENTICAL_ROW -> Res.string.variant_identical_row
    SkyjoVariant.STRAIGHT -> Res.string.variant_straight
    SkyjoVariant.GAMBLER -> Res.string.variant_gambler
    SkyjoVariant.DOUBLE_DISCARD -> Res.string.variant_double_discard
    SkyjoVariant.ME_FIRST -> Res.string.variant_me_first
}

/** Description d'une variante, aux mêmes endroits. */
internal fun skyjoVariantDescription(variant: SkyjoVariant): StringResource = when (variant) {
    SkyjoVariant.CLOSING_BONUS -> Res.string.variant_closing_bonus_desc
    SkyjoVariant.RESCUE -> Res.string.variant_rescue_desc
    SkyjoVariant.MILESTONES -> Res.string.variant_milestones_desc
    SkyjoVariant.SURVIVAL -> Res.string.variant_survival_desc
    SkyjoVariant.RESCUE_KIT -> Res.string.variant_rescue_kit_desc
    SkyjoVariant.IDENTICAL_ROW -> Res.string.variant_identical_row_desc
    SkyjoVariant.STRAIGHT -> Res.string.variant_straight_desc
    SkyjoVariant.GAMBLER -> Res.string.variant_gambler_desc
    SkyjoVariant.DOUBLE_DISCARD -> Res.string.variant_double_discard_desc
    SkyjoVariant.ME_FIRST -> Res.string.variant_me_first_desc
}
