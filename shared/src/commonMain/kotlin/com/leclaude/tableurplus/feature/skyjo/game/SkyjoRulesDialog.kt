package com.leclaude.tableurplus.feature.skyjo.game

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.feature.game.RuleItem
import com.leclaude.tableurplus.feature.game.RulesDialog
import com.leclaude.tableurplus.feature.game.RulesSectionTitle
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoVariantInfo
import com.leclaude.tableurplus.feature.skyjo.setup.skyjoEndLabel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_end
import com.leclaude.tableurplus.resources.new_game_variants
import com.leclaude.tableurplus.resources.rules_bonus
import com.leclaude.tableurplus.resources.rules_closing
import com.leclaude.tableurplus.resources.rules_closing_desc
import com.leclaude.tableurplus.resources.rules_last_turn_no
import com.leclaude.tableurplus.resources.rules_last_turn_yes
import com.leclaude.tableurplus.resources.rules_lowest_wins
import com.leclaude.tableurplus.resources.rules_start
import com.leclaude.tableurplus.resources.rules_start_desc
import com.leclaude.tableurplus.ui.format.score
import org.jetbrains.compose.resources.stringResource
import kotlin.String
import kotlin.Unit

/** Rappel des règles d'une partie : ce qui vaut toujours, puis les variantes actives et leurs réglages. */
@Composable
fun SkyjoRulesDialog(settings: SkyjoGameSettings, onDismiss: () -> Unit) {
    RulesDialog(onDismiss) {
        RuleItem(stringResource(Res.string.rules_start), stringResource(Res.string.rules_start_desc))
        RuleItem(stringResource(Res.string.rules_closing), stringResource(Res.string.rules_closing_desc))
        RuleItem(stringResource(Res.string.new_game_end), endDescription(settings))
        val variants = SkyjoVariantInfo.active(settings)
        if (variants.isNotEmpty()) RulesSectionTitle(stringResource(Res.string.new_game_variants))
        variants.forEach { info ->
            RuleItem(stringResource(info.title), description(info, settings))
        }
    }
}

@Composable
private fun endDescription(settings: SkyjoGameSettings): String {
    val label = skyjoEndLabel(settings.end).replaceFirstChar(Char::uppercase)
    return "$label. " + stringResource(Res.string.rules_lowest_wins)
}

@Composable
private fun description(info: SkyjoVariantInfo, settings: SkyjoGameSettings): String {
    val variants = settings.variants
    val details = when (info) {
        SkyjoVariantInfo.MILESTONES -> variants.milestoneBonus?.let {
            stringResource(Res.string.rules_bonus, score(it))
        }

        SkyjoVariantInfo.GAMBLER -> stringResource(
            if (variants.gamblerOnLastTurn) Res.string.rules_last_turn_yes else Res.string.rules_last_turn_no,
        )

        else -> null
    }
    return listOfNotNull(stringResource(info.description), details).joinToString(" ")
}
