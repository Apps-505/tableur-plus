package com.leclaude.tableurplus.feature.papayoo.round

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDeck
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.entry_all_assigned
import com.leclaude.tableurplus.resources.entry_detail_hint
import com.leclaude.tableurplus.resources.entry_detail_title
import com.leclaude.tableurplus.resources.entry_mode_detail
import com.leclaude.tableurplus.resources.entry_papayoo_button
import com.leclaude.tableurplus.resources.entry_papayoo_missing
import com.leclaude.tableurplus.resources.entry_papayoo_played_by
import com.leclaude.tableurplus.resources.entry_payoo_item
import com.leclaude.tableurplus.resources.entry_unassigned
import com.leclaude.tableurplus.ui.components.ChoiceColors
import com.leclaude.tableurplus.ui.components.PlayerTile
import com.leclaude.tableurplus.ui.components.PlayerTiles
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Saisie détaillée : on coche les Payoos du joueur affiché et on lui attribue le Papayoo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PapayooDetailCard(entry: PapayooRoundEntryUi, actions: PapayooRoundEntryActions) {
    val form = entry.form
    val player = form.detailPlayer ?: return
    val points = form.tally.trickPoints(entry.seats.map { it.id })
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PlayerTiles(
                question = stringResource(Res.string.entry_mode_detail),
                players = entry.seats.map {
                    PlayerTile(it.id, it.name, it.colorIndex, detail = (points[it.id] ?: 0).toString())
                },
                selected = player,
                onSelect = actions.onDetailPlayer,
            )
            val name = entry.seats.firstOrNull { it.id == player }?.name.orEmpty()
            Text(stringResource(Res.string.entry_detail_title, name), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(Res.string.entry_detail_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (payoo in PapayooDeck.PAYOO_MIN..PapayooDeck.PAYOO_MAX) {
                    PayooButton(
                        payoo = payoo,
                        checked = payoo in form.payoos[player].orEmpty(),
                        enabled = !PapayooRoundEntryLogic.isTakenByOther(form, player, payoo),
                        onToggle = { actions.onTogglePayoo(payoo) },
                    )
                }
            }
            PapayooToggle(entry, checked = form.detailPapayooHolder == player, onToggle = actions.onToggleDetailPapayoo)
            if (entry.variants.revenge != null) {
                PapayooPlayerTiles(
                    label = stringResource(Res.string.entry_papayoo_played_by),
                    seats = entry.seats,
                    selected = form.papayooGiver,
                    onSelect = actions.onPapayooGiver,
                )
                PapayooRevengeNote(entry)
            }
            val unassigned = form.tally.unassignedPayoos.size
            Text(
                text = when {
                    unassigned > 0 -> pluralStringResource(Res.plurals.entry_unassigned, unassigned, unassigned)
                    form.detailPapayooHolder == null -> stringResource(Res.string.entry_papayoo_missing)
                    else -> stringResource(Res.string.entry_all_assigned)
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (form.tally.isComplete) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun PayooButton(payoo: Int, checked: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(Res.string.entry_payoo_item, payoo)
    Surface(
        modifier = Modifier
            .size(width = PAYOO_BUTTON_WIDTH.dp, height = PAYOO_BUTTON_HEIGHT.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(10.dp),
        color = when {
            checked -> colors.primary
            enabled -> colors.surface
            else -> colors.surfaceVariant
        },
        border = BorderStroke(1.dp, if (checked) colors.primary else colors.outlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = payoo.toString(),
                style = ScoreTextStyle.copy(fontSize = 17.sp),
                color = when {
                    checked -> colors.onPrimary
                    enabled -> colors.onSurface
                    else -> colors.outline
                },
            )
        }
    }
}

@Composable
private fun PapayooToggle(entry: PapayooRoundEntryUi, checked: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val suit = entry.papayooSuit?.let { " · 7 ${papayooSuitSymbol(it)}" }.orEmpty()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() }),
        shape = RoundedCornerShape(12.dp),
        color = ChoiceColors.container(checked),
        border = ChoiceColors.border(checked),
    ) {
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(stringResource(Res.string.entry_papayoo_button) + suit, style = MaterialTheme.typography.titleSmall)
        }
    }
}

private const val PAYOO_BUTTON_WIDTH = 56
private const val PAYOO_BUTTON_HEIGHT = 48
