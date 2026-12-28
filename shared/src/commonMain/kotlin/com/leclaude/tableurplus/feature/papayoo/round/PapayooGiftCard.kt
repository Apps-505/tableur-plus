package com.leclaude.tableurplus.feature.papayoo.round

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.papayoo.game.PapayooRevengeIcon
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.entry_papayoo_kept_hint
import com.leclaude.tableurplus.resources.entry_papayoo_title
import com.leclaude.tableurplus.resources.entry_played_by
import com.leclaude.tableurplus.resources.entry_player_choice
import com.leclaude.tableurplus.resources.entry_revenge
import com.leclaude.tableurplus.resources.entry_taken_by
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import org.jetbrains.compose.resources.stringResource

/** Variante « Vengeance », saisie rapide : qui a joué le Papayoo et qui l'a ramassé, tous deux obligatoires. */
@Composable
internal fun PapayooGiftCard(entry: PapayooRoundEntryUi, actions: PapayooRoundEntryActions) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(Res.string.entry_papayoo_title) +
                    entry.papayooSuit?.let { " (7 ${papayooSuitSymbol(it)})" }.orEmpty(),
                style = MaterialTheme.typography.titleSmall,
            )
            PapayooPlayerTiles(
                label = stringResource(Res.string.entry_played_by),
                seats = entry.seats,
                selected = entry.form.papayooGiver,
                onSelect = actions.onPapayooGiver,
            )
            PapayooPlayerTiles(
                label = stringResource(Res.string.entry_taken_by),
                seats = entry.seats,
                selected = entry.form.papayooHolder,
                onSelect = actions.onPapayooHolder,
            )
            PapayooRevengeNote(entry)
            Text(
                text = stringResource(Res.string.entry_papayoo_kept_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Un joueur à désigner parmi ceux de la manche, par son icône et son nom. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PapayooPlayerTiles(
    label: String,
    seats: List<PapayooSeatUi>,
    selected: PlayerId?,
    onSelect: (PlayerId) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            seats.forEach { seat -> PlayerTile(label, seat, seat.id == selected, onSelect = { onSelect(seat.id) }) }
        }
    }
}

@Composable
private fun PlayerTile(label: String, seat: PapayooSeatUi, selected: Boolean, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(Res.string.entry_player_choice, label, seat.name)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.secondaryContainer else colors.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.secondary else colors.outlineVariant),
        modifier = Modifier
            .width(TILE_WIDTH.dp)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onSelect() })
            .semantics { contentDescription = description },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            // Nom déjà lu avec la question.
            modifier = Modifier
                .padding(horizontal = 2.dp, vertical = 6.dp)
                .clearAndSetSemantics {},
        ) {
            PlayerAvatar(seat.name, seat.colorIndex, size = 28.dp)
            Text(
                text = seat.name,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Annonce la vengeance, dès que les deux joueurs sont désignés. */
@Composable
internal fun PapayooRevengeNote(entry: PapayooRoundEntryUi) {
    val taken = entry.evaluation.revenge ?: return
    val names = entry.seats.associate { it.id to it.name }
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PapayooRevengeIcon(16.dp)
            Text(
                text = stringResource(
                    Res.string.entry_revenge,
                    names[taken.revenge.avenger].orEmpty(),
                    names[taken.revenge.culprit].orEmpty(),
                    taken.points,
                ),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

private const val TILE_WIDTH = 52
