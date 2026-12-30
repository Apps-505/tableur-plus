package com.leclaude.tableurplus.feature.skullking.round

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.skull_king_impossible_tricks
import com.leclaude.tableurplus.resources.skull_king_kraken_trick
import com.leclaude.tableurplus.resources.skull_king_missing_tricks
import com.leclaude.tableurplus.resources.skull_king_whale_trick
import com.leclaude.tableurplus.resources.skull_king_wrong_bonus
import com.leclaude.tableurplus.resources.skull_king_wrong_total
import com.leclaude.tableurplus.ui.components.EntryIssue
import com.leclaude.tableurplus.ui.format.enumeration
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Une case à cocher par carte qui a pu faire perdre un pli. */
@Composable
internal fun SkullKingLostTricksCard(entry: SkullKingRoundEntryUi, onLostTrick: (SkullKingVariant, Boolean) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        entry.lostTrickVariants.forEach { variant ->
            when (variant) {
                SkullKingVariant.KRAKEN -> LostTrickLine(
                    label = stringResource(Res.string.skull_king_kraken_trick),
                    checked = entry.form.krakenTrick,
                    onChecked = { onLostTrick(variant, it) },
                )

                SkullKingVariant.WHITE_WHALE -> LostTrickLine(
                    label = stringResource(Res.string.skull_king_whale_trick),
                    checked = entry.form.whaleTrick,
                    onChecked = { onLostTrick(variant, it) },
                )

                SkullKingVariant.KEPT_BONUS, SkullKingVariant.LOOT -> Unit
            }
        }
    }
}

@Composable
private fun LostTrickLine(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChecked)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, style = MaterialTheme.typography.titleSmall)
    }
}

/** Ce qui empêche de valider la manche, dans l'ordre de l'écran. */
@Composable
internal fun SkullKingTrickIssues(entry: SkullKingRoundEntryUi) {
    val evaluation = entry.evaluation
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (evaluation.missingTricks.isNotEmpty()) {
            EntryIssue(
                stringResource(
                    Res.string.skull_king_missing_tricks,
                    enumeration(entry.names(evaluation.missingTricks)),
                ),
                wrong = false,
            )
        }
        if (evaluation.impossibleTricks.isNotEmpty()) {
            EntryIssue(
                stringResource(
                    Res.string.skull_king_impossible_tricks,
                    enumeration(entry.names(evaluation.impossibleTricks)),
                    entry.round.cards,
                ),
                wrong = true,
            )
        } else if (evaluation.wrongTotal) {
            EntryIssue(
                pluralStringResource(
                    Res.plurals.skull_king_wrong_total,
                    evaluation.totalTricks,
                    evaluation.totalTricks,
                    evaluation.expectedTricks,
                ),
                wrong = true,
            )
        }
        evaluation.wrongBonuses.forEach { player ->
            val range = evaluation.seats.getValue(player).range
            EntryIssue(
                stringResource(Res.string.skull_king_wrong_bonus, entry.name(player), range.step, range.max),
                wrong = true,
            )
        }
    }
}
