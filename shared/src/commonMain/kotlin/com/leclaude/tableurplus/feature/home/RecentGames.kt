package com.leclaude.tableurplus.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.feature.gamelist.GameListItem
import com.leclaude.tableurplus.feature.gamelist.GameOutcome
import com.leclaude.tableurplus.feature.gamelist.gameTitle
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.home_recent_games
import com.leclaude.tableurplus.ui.format.relativeDate
import com.leclaude.tableurplus.ui.games.GameIcon
import org.jetbrains.compose.resources.stringResource
import kotlin.Long
import kotlin.Unit

/** Dernières parties, une par ligne dans une seule carte. */
@Composable
internal fun RecentGames(games: List<GameListItem>, now: Long, onOpen: (GameListItem) -> Unit) {
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.home_recent_games),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Card(shape = RoundedCornerShape(16.dp)) {
            games.forEachIndexed { index, game ->
                if (index > 0) HorizontalDivider()
                RecentGameLine(game, now, onOpen = { onOpen(game) })
            }
        }
    }
}

@Composable
private fun RecentGameLine(game: GameListItem, now: Long, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GameIcon(game.game, size = 36.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = gameTitle(game),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = relativeDate(game.savedAt, now),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        GameOutcome(game, size = 34.dp)
    }
}
