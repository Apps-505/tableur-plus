package com.leclaude.tableurplus.feature.papayoo.round

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.papayoo.game.PapayooRevengeIcon
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.entry_papayoo_kept_hint
import com.leclaude.tableurplus.resources.entry_papayoo_title
import com.leclaude.tableurplus.resources.entry_played_by
import com.leclaude.tableurplus.resources.entry_revenge
import com.leclaude.tableurplus.resources.entry_taken_by
import com.leclaude.tableurplus.ui.components.PlayerTile
import com.leclaude.tableurplus.ui.components.PlayerTiles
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

/** [label], puis un joueur à désigner parmi ceux de la manche. */
@Composable
internal fun PapayooPlayerTiles(
    label: String,
    seats: List<PapayooSeatUi>,
    selected: PlayerId?,
    onSelect: (PlayerId) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        PlayerTiles(label, seats.map { PlayerTile(it.id, it.name, it.colorIndex) }, selected, onSelect)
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
