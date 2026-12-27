package com.leclaude.tableurplus.feature.papayoo.game

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDeck
import com.leclaude.tableurplus.feature.game.RuleItem
import com.leclaude.tableurplus.feature.game.RulesDialog
import com.leclaude.tableurplus.feature.papayoo.round.PapayooPassDirection
import com.leclaude.tableurplus.feature.papayoo.round.papayooDirectionLabel
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooVariantTag
import com.leclaude.tableurplus.feature.papayoo.setup.papayooVariantLabel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_target
import com.leclaude.tableurplus.resources.new_game_target_hint
import com.leclaude.tableurplus.resources.new_game_target_value
import com.leclaude.tableurplus.resources.rules_bet_equal
import com.leclaude.tableurplus.resources.rules_bet_fixed
import com.leclaude.tableurplus.resources.rules_bet_none
import com.leclaude.tableurplus.resources.rules_card_points
import com.leclaude.tableurplus.resources.rules_card_points_desc
import com.leclaude.tableurplus.resources.rules_pass_cards
import com.leclaude.tableurplus.resources.rules_pass_round
import com.leclaude.tableurplus.resources.rules_pass_round_none
import com.leclaude.tableurplus.resources.rules_rotation_left_right
import com.leclaude.tableurplus.resources.rules_rotation_left_right_none
import com.leclaude.tableurplus.resources.rules_rotation_progressive
import com.leclaude.tableurplus.resources.start_pass
import com.leclaude.tableurplus.resources.variant_bet_desc
import com.leclaude.tableurplus.resources.variant_exact_score_desc
import com.leclaude.tableurplus.resources.variant_grand_slam_desc
import com.leclaude.tableurplus.resources.variant_payoo_one_desc
import com.leclaude.tableurplus.resources.variant_rotation_desc
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Rappel des règles d'une partie : ce qui vaut toujours, puis les variantes actives et leurs réglages. */
@Composable
fun PapayooRulesDialog(rules: PapayooRulesUi, onDismiss: () -> Unit) {
    RulesDialog(onDismiss) {
        RuleItem(
            stringResource(Res.string.rules_card_points),
            stringResource(Res.string.rules_card_points_desc, PapayooDeck.PAPAYOO_VALUE, PapayooDeck.ROUND_TOTAL),
        )
        RuleItem(stringResource(Res.string.new_game_target), targetDescription(rules.target))
        RuleItem(stringResource(Res.string.start_pass), passDescription(rules))
        PapayooVariantTag.of(rules.variants).forEach { tag ->
            RuleItem(papayooVariantLabel(tag), variantDescription(tag, rules.variants))
        }
    }
}

@Composable
private fun targetDescription(target: Int): String =
    pluralStringResource(Res.plurals.new_game_target_value, target, target) + ". " +
        stringResource(Res.string.new_game_target_hint)

@Composable
private fun passDescription(rules: PapayooRulesUi): String {
    if (rules.direction == PapayooPassDirection.None) {
        return stringResource(Res.string.rules_pass_round_none, rules.nextRound)
    }
    val cards = pluralStringResource(Res.plurals.rules_pass_cards, rules.cardsToPass, rules.cardsToPass)
    return stringResource(
        Res.string.rules_pass_round,
        rules.nextRound,
        cards,
        papayooDirectionLabel(rules.direction),
    )
}

@Composable
private fun variantDescription(tag: PapayooVariantTag, variants: PapayooVariants): String = when (tag) {
    PapayooVariantTag.GRAND_SLAM -> stringResource(Res.string.variant_grand_slam_desc)

    PapayooVariantTag.PAYOO_ONE -> stringResource(Res.string.variant_payoo_one_desc)

    PapayooVariantTag.BET -> listOfNotNull(
        stringResource(Res.string.variant_bet_desc),
        variants.bet?.let { penaltyDescription(it.missPenalty) },
    ).joinToString(" ")

    PapayooVariantTag.ROTATION -> listOfNotNull(
        stringResource(Res.string.variant_rotation_desc),
        variants.passRotation?.let { rotationDescription(it) },
    ).joinToString(" ")

    PapayooVariantTag.EXACT_SCORE -> stringResource(Res.string.variant_exact_score_desc)
}

@Composable
private fun penaltyDescription(penalty: PapayooBetPenalty): String = when (penalty) {
    PapayooBetPenalty.EqualToBet -> stringResource(Res.string.rules_bet_equal)

    is PapayooBetPenalty.Fixed -> if (penalty.points == 0) {
        stringResource(Res.string.rules_bet_none)
    } else {
        pluralStringResource(Res.plurals.rules_bet_fixed, penalty.points, penalty.points)
    }
}

@Composable
private fun rotationDescription(rotation: PapayooPassRotation): String = stringResource(
    when (rotation) {
        is PapayooPassRotation.LeftRight -> if (rotation.withNoPassRound) {
            Res.string.rules_rotation_left_right_none
        } else {
            Res.string.rules_rotation_left_right
        }

        PapayooPassRotation.Progressive -> Res.string.rules_rotation_progressive
    },
)
