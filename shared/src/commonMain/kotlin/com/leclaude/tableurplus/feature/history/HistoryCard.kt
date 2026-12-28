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
import com.leclaude.tableurplus.resources.game_details
import com.leclaude.tableurplus.resources.ic_details_3
import com.leclaude.tableurplus.resources.ic_details_2
import com.leclaude.tableurplus.resources.ic_details_1
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import com.leclaude.tableurplus.resources.stats_title
import com.leclaude.tableurplus.resources.ic_duplicate
import com.leclaude.tableurplus.resources.ic_stats
import com.leclaude.tableurplus.resources.ic_series_3
import com.leclaude.tableurplus.resources.ic_series_2
import com.leclaude.tableurplus.resources.ic_series_1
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
    val gap = Arrangement.spacedBy(8.dp)
    val open = { actions.onOpen(item.game, item.gameId) }
    val seriesIcon = Res.drawable.ic_series_2
    val details = when (mode.last()) {
        '1' -> Res.drawable.ic_details_1
        '2' -> Res.drawable.ic_details_2
        else -> Res.drawable.ic_details_3
    }
    val row = Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Max)
    Column(verticalArrangement = gap) {
        if (item.finished) {
            Row(row, horizontalArrangement = gap) {
                val half = Modifier.weight(1f).fillMaxHeight()
                ProtoButton(stringResource(Res.string.game_replay), Res.drawable.ic_replay, half, main = true)
                ProtoButton(stringResource(Res.string.game_details), details, half)
            }
            Row(row, horizontalArrangement = gap) {
                val half = Modifier.weight(1f).fillMaxHeight()
                ProtoButton(stringResource(Res.string.history_duplicate), Res.drawable.ic_duplicate, half)
                ProtoButton(stringResource(seriesLabel), seriesIcon, half)
            }
        } else {
            Row(row, horizontalArrangement = gap) {
                val half = Modifier.weight(1f).fillMaxHeight()
                ActionButton(stringResource(Res.string.history_open), open, half)
                ProtoButton(stringResource(Res.string.history_duplicate), Res.drawable.ic_duplicate, half)
            }
            ProtoButton(stringResource(seriesLabel), seriesIcon, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ProtoButton(label: String, icon: org.jetbrains.compose.resources.DrawableResource, modifier: Modifier, main: Boolean = false) {
    val shape = RoundedCornerShape(12.dp)
    val padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
    val content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        Icon(painterResource(icon), null, Modifier.size(20.dp))
        androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
    val m = modifier.heightIn(min = 48.dp)
    if (main) androidx.compose.material3.Button({}, m, shape = shape, contentPadding = padding, content = content)
    else androidx.compose.material3.OutlinedButton({}, m, shape = shape, contentPadding = padding, content = content)
}

private const val TO_THE_RIGHT = -90f
