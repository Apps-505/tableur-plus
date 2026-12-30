package com.leclaude.tableurplus.feature.skullking.game

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingDealRules
import com.leclaude.tableurplus.feature.game.RuleItem
import com.leclaude.tableurplus.feature.game.RulesDialog
import com.leclaude.tableurplus.feature.game.RulesSectionTitle
import com.leclaude.tableurplus.feature.skullking.setup.skullKingVariantDescription
import com.leclaude.tableurplus.feature.skullking.setup.skullKingVariantTitle
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.counter_highest_wins
import com.leclaude.tableurplus.resources.new_game_end
import com.leclaude.tableurplus.resources.new_game_variants
import com.leclaude.tableurplus.resources.skull_king_rules_bonus
import com.leclaude.tableurplus.resources.skull_king_rules_bonus_desc
import com.leclaude.tableurplus.resources.skull_king_rules_bonus_made
import com.leclaude.tableurplus.resources.skull_king_rules_cards
import com.leclaude.tableurplus.resources.skull_king_rules_cards_desc
import com.leclaude.tableurplus.resources.skull_king_rules_cards_max
import com.leclaude.tableurplus.resources.skull_king_rules_end
import com.leclaude.tableurplus.resources.skull_king_rules_ghost
import com.leclaude.tableurplus.resources.skull_king_rules_ghost_desc
import com.leclaude.tableurplus.resources.skull_king_rules_made
import com.leclaude.tableurplus.resources.skull_king_rules_made_desc
import com.leclaude.tableurplus.resources.skull_king_rules_missed
import com.leclaude.tableurplus.resources.skull_king_rules_missed_desc
import com.leclaude.tableurplus.resources.skull_king_rules_starter
import com.leclaude.tableurplus.resources.skull_king_rules_starter_desc
import org.jetbrains.compose.resources.stringResource

/** Rappel des règles : ce qui vaut toujours à [playerCount] joueurs, puis les variantes actives. */
@Composable
fun SkullKingRulesDialog(variants: SkullKingVariants, playerCount: Int, onDismiss: () -> Unit) {
    RulesDialog(onDismiss) {
        RuleItem(stringResource(Res.string.skull_king_rules_cards), cards(playerCount))
        RuleItem(
            stringResource(Res.string.skull_king_rules_starter),
            stringResource(Res.string.skull_king_rules_starter_desc),
        )
        RuleItem(
            stringResource(Res.string.skull_king_rules_made),
            stringResource(Res.string.skull_king_rules_made_desc),
        )
        RuleItem(
            stringResource(Res.string.skull_king_rules_missed),
            stringResource(Res.string.skull_king_rules_missed_desc),
        )
        RuleItem(stringResource(Res.string.skull_king_rules_bonus), bonuses(variants))
        if (playerCount == 2) {
            RuleItem(
                stringResource(Res.string.skull_king_rules_ghost),
                stringResource(Res.string.skull_king_rules_ghost_desc),
            )
        }
        RuleItem(
            stringResource(Res.string.new_game_end),
            stringResource(Res.string.skull_king_rules_end, SkullKingGameLimits.ROUNDS) + " " +
                stringResource(Res.string.counter_highest_wins),
        )
        val active = SkullKingVariant.active(variants)
        if (active.isNotEmpty()) RulesSectionTitle(stringResource(Res.string.new_game_variants))
        active.forEach {
            RuleItem(stringResource(skullKingVariantTitle(it)), stringResource(skullKingVariantDescription(it)) + ".")
        }
    }
}

/** Le plafond n'est dit que s'il joue : le paquet ne permet pas toujours dix cartes chacun. */
@Composable
private fun cards(playerCount: Int): String {
    val most = SkullKingDealRules.cards(SkullKingGameLimits.ROUNDS, playerCount)
    return listOfNotNull(
        stringResource(Res.string.skull_king_rules_cards_desc),
        if (most < SkullKingGameLimits.ROUNDS) stringResource(Res.string.skull_king_rules_cards_max, most) else null,
    ).joinToString(" ")
}

@Composable
private fun bonuses(variants: SkullKingVariants): String = listOfNotNull(
    stringResource(Res.string.skull_king_rules_bonus_desc),
    if (variants.keptBonus) null else stringResource(Res.string.skull_king_rules_bonus_made),
).joinToString(" ")
