package com.leclaude.tableurplus.feature.skyjo.setup

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariant
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.end_limit
import com.leclaude.tableurplus.resources.end_max_rounds
import com.leclaude.tableurplus.resources.end_rounds
import com.leclaude.tableurplus.resources.mode_classic
import com.leclaude.tableurplus.resources.mode_skyjobar
import com.leclaude.tableurplus.resources.new_game_limit_value
import com.leclaude.tableurplus.resources.new_game_rounds_max_value
import com.leclaude.tableurplus.resources.rounds_count
import com.leclaude.tableurplus.resources.variant_survival
import com.leclaude.tableurplus.ui.format.score
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.String

/** Nom d'une variante, avec le bonus choisi pour les paliers : « Paliers (−10) ». */
@Composable
fun skyjoVariantLabel(variant: SkyjoVariant, variants: SkyjoVariants): String {
    val name = stringResource(skyjoVariantTitle(variant))
    val bonus = variants.milestoneBonus
    return if (variant == SkyjoVariant.MILESTONES && bonus != null) "$name (${score(bonus)})" else name
}

/** Variantes en vigueur, séparées par des virgules ; null s'il n'y en a pas. */
@Composable
fun skyjoVariantsLabel(settings: SkyjoGameSettings): String? = SkyjoVariant.active(settings)
    .map { skyjoVariantLabel(it, settings.variants) }
    .takeIf { it.isNotEmpty() }
    ?.joinToString(", ")

@Composable
fun skyjoModeName(mode: SkyjoGameMode): String = stringResource(
    when (mode) {
        SkyjoGameMode.CLASSIC -> Res.string.mode_classic
        SkyjoGameMode.SKYJOBAR -> Res.string.mode_skyjobar
        SkyjoGameMode.SURVIVAL -> Res.string.variant_survival
    },
)

/** Fin de partie à côté d'autres informations : « limite 100 », « limite 100, 15 manches max », « en 5 manches ». */
@Composable
fun skyjoEndLabel(end: SkyjoGameEnd): String = when (end) {
    is SkyjoGameEnd.RoundCount -> pluralStringResource(Res.plurals.end_rounds, end.rounds, end.rounds)

    is SkyjoGameEnd.PointLimit -> listOfNotNull(
        stringResource(Res.string.end_limit, end.limit),
        end.maxRounds?.let { pluralStringResource(Res.plurals.end_max_rounds, it, it) },
    ).joinToString(", ")
}

/** Fin de partie seule : « 100 points », « 100 points, 15 manches maximum », « 5 manches ». */
@Composable
fun skyjoEndSummary(end: SkyjoGameEnd): String = when (end) {
    is SkyjoGameEnd.RoundCount -> pluralStringResource(Res.plurals.rounds_count, end.rounds, end.rounds)

    is SkyjoGameEnd.PointLimit -> listOfNotNull(
        pluralStringResource(Res.plurals.new_game_limit_value, end.limit, end.limit),
        end.maxRounds?.let { pluralStringResource(Res.plurals.new_game_rounds_max_value, it, it) },
    ).joinToString(", ")
}
