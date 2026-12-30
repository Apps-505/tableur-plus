package com.leclaude.tableurplus.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.feature.gamelist.GameListItem
import com.leclaude.tableurplus.feature.gamelist.GameRow
import com.leclaude.tableurplus.feature.gamelist.GameRowUi
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_details
import com.leclaude.tableurplus.resources.game_replay
import com.leclaude.tableurplus.resources.games_count
import com.leclaude.tableurplus.resources.history_duplicate
import com.leclaude.tableurplus.resources.history_open
import com.leclaude.tableurplus.resources.ic_details
import com.leclaude.tableurplus.resources.ic_duplicate
import com.leclaude.tableurplus.resources.ic_expand
import com.leclaude.tableurplus.resources.ic_replay
import com.leclaude.tableurplus.resources.ic_series_add
import com.leclaude.tableurplus.resources.series_add_to
import com.leclaude.tableurplus.resources.series_edit
import com.leclaude.tableurplus.resources.series_total
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.format.seriesLeadersText
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Partie qui n'est dans aucune série. */
@Composable
fun HistoryCard(game: GameRowUi, now: Long, open: Boolean, onToggle: () -> Unit, actions: HistoryActions) {
    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        GameRow(game, now, open, onToggle) { GameButtons(game.item, Res.string.series_add_to, actions) }
    }
}

/** Série et ses parties. Toucher le titre ouvre la série ; [openGame] : partie dépliée. */
@Composable
internal fun HistorySeriesCard(
    series: HistoryEntryUi.OfSeries,
    now: Long,
    openGame: Long?,
    onToggle: (Long) -> Unit,
    actions: HistoryActions,
) {
    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        SeriesTitle(series, onOpen = { actions.onOpenSeries(series.id) })
        series.games.forEach { game ->
            val id = game.item.gameId
            HorizontalDivider()
            GameRow(game, now, open = openGame == id, onToggle = { onToggle(id) }) {
                GameButtons(game.item, Res.string.series_edit, actions)
            }
        }
    }
}

@Composable
private fun SeriesTitle(series: HistoryEntryUi.OfSeries, onOpen: () -> Unit) {
    val count = pluralStringResource(Res.plurals.games_count, series.gameCount, series.gameCount)
    Row(
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(series.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (series.leaders.isEmpty()) count else count + " · " + seriesLeadersText(series.leaders),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(Res.string.series_total),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
        Icon(
            painter = painterResource(Res.drawable.ic_expand),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.rotate(TO_THE_RIGHT),
        )
    }
}

/**
 * Partie terminée : « Rejouer », « Détails », « Dupliquer » et ses séries, deux par ligne.
 * En cours : « Ouvrir », « Dupliquer », puis ses séries.
 */
@Composable
private fun GameButtons(item: GameListItem, seriesLabel: StringResource, actions: HistoryActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (item.finished) {
            ButtonRow { half ->
                ActionButton(
                    label = stringResource(Res.string.game_replay),
                    onClick = { actions.onReplay(item.game.playable, item.gameId) },
                    modifier = half,
                    icon = Res.drawable.ic_replay,
                )
                SecondaryButton(
                    label = stringResource(Res.string.game_details),
                    onClick = { actions.onOpen(item.game.playable, item.gameId) },
                    modifier = half,
                    icon = Res.drawable.ic_details,
                )
            }
            ButtonRow { half ->
                DuplicateButton(item, actions, half)
                SeriesButton(item, seriesLabel, actions, half)
            }
        } else {
            ButtonRow { half ->
                ActionButton(
                    label = stringResource(Res.string.history_open),
                    onClick = { actions.onOpen(item.game.playable, item.gameId) },
                    modifier = half,
                )
                DuplicateButton(item, actions, half)
            }
            SeriesButton(item, seriesLabel, actions, Modifier.fillMaxWidth())
        }
    }
}

/** Deux boutons de même largeur et de même hauteur, même si un texte passe sur deux lignes. */
@Composable
private fun ButtonRow(buttons: @Composable (half: Modifier) -> Unit) {
    Row(modifier = Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        buttons(
            Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
    }
}

@Composable
private fun DuplicateButton(item: GameListItem, actions: HistoryActions, modifier: Modifier) {
    SecondaryButton(
        label = stringResource(Res.string.history_duplicate),
        onClick = { actions.onDuplicate(item.game.playable, item.gameId) },
        modifier = modifier,
        icon = Res.drawable.ic_duplicate,
    )
}

@Composable
private fun SeriesButton(item: GameListItem, label: StringResource, actions: HistoryActions, modifier: Modifier) {
    SecondaryButton(
        label = stringResource(label),
        onClick = { actions.onEditSeries(item.game.playable, item.gameId) },
        modifier = modifier,
        icon = Res.drawable.ic_series_add,
    )
}

private const val TO_THE_RIGHT = -90f
