package com.leclaude.tableurplus.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.leclaude.tableurplus.resources.game_replay
import com.leclaude.tableurplus.resources.ic_replay
import com.leclaude.tableurplus.resources.games_count
import com.leclaude.tableurplus.resources.history_duplicate
import com.leclaude.tableurplus.resources.history_open
import com.leclaude.tableurplus.resources.ic_expand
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
internal fun HistoryCard(game: GameRowUi, now: Long, open: Boolean, onToggle: () -> Unit, actions: HistoryActions) {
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

@Composable
private fun GameButtons(item: GameListItem, seriesLabel: StringResource, actions: HistoryActions) {
    val mode = com.leclaude.tableurplus.feature.home.Proto.history
    val replay = stringResource(Res.string.game_replay)
    val icon = Res.drawable.ic_replay
    val gap = Arrangement.spacedBy(8.dp)
    val open = { actions.onOpen(item.game, item.gameId) }
    val duplicate = { actions.onDuplicate(item.game, item.gameId) }
    val series = { actions.onEditSeries(item.game, item.gameId) }
    val w = Modifier.fillMaxWidth()
    Column(verticalArrangement = gap) {
        Row(horizontalArrangement = gap) {
            val half = Modifier.weight(1f)
            if (mode == "B") {
                ActionButton(replay, {}, half, icon)
                SecondaryButton(stringResource(Res.string.history_open), open, half)
            } else {
                ActionButton(stringResource(Res.string.history_open), open, half)
                SecondaryButton(replay, {}, half)
            }
        }
        if (mode == "C") {
            SecondaryButton(stringResource(Res.string.history_duplicate), duplicate, w)
            SecondaryButton(stringResource(seriesLabel), series, w)
        } else {
            Row(horizontalArrangement = gap) {
                val half = Modifier.weight(1f)
                SecondaryButton(stringResource(Res.string.history_duplicate), duplicate, half)
                SecondaryButton(stringResource(seriesLabel), series, half)
            }
        }
    }
}

private const val TO_THE_RIGHT = -90f
