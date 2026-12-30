package com.leclaude.tableurplus.feature.stats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.domain.stats.GameStats
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.games_count
import com.leclaude.tableurplus.resources.history_collapsed
import com.leclaude.tableurplus.resources.history_expanded
import com.leclaude.tableurplus.resources.ic_expand
import com.leclaude.tableurplus.resources.rounds_count
import com.leclaude.tableurplus.resources.stats_average_place
import com.leclaude.tableurplus.resources.stats_mean
import com.leclaude.tableurplus.resources.stats_per_round
import com.leclaude.tableurplus.resources.stats_wins
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean
import kotlin.Long
import kotlin.Unit

/**
 * Statistiques à un jeu. À plusieurs, la carte résume et se déplie ; [alone] : elle n'a que la moyenne par manche
 * et le détail, toujours visible.
 */
@Composable
internal fun GameStatsCard(stats: GameStatsUi, now: Long, alone: Boolean, open: Boolean, onToggle: () -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        val state = stringResource(if (open) Res.string.history_expanded else Res.string.history_collapsed)
        val toggle = Modifier
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = state }
        Column(modifier = if (alone) Modifier else toggle) {
            Title(stats, showArrow = !alone, open = open)
            if (!alone) KeyFigures(stats.common)
        }
        if (alone || open) {
            HorizontalDivider()
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (alone) StatLine(stringResource(Res.string.stats_mean), average(stats.common.roundScores?.mean))
                GameDetails(stats, now)
            }
            val bins = stats.bins
            if (bins != null && stats.common.roundsPlayed > 0) {
                HorizontalDivider()
                Distribution(bins.ranges, stats.common.distribution)
            }
        }
    }
}

@Composable
private fun Title(stats: GameStatsUi, showArrow: Boolean, open: Boolean) {
    val colors = MaterialTheme.colorScheme
    val games = stats.common.gamesPlayed
    val rounds = stats.common.roundsPlayed
    Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GameIcon(stats.game, size = 40.dp, described = false)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stats.game.title(),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = pluralStringResource(Res.plurals.games_count, games, games) +
                    " · " + pluralStringResource(Res.plurals.rounds_count, rounds, rounds),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        if (showArrow) {
            Icon(
                painter = painterResource(Res.drawable.ic_expand),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.rotate(if (open) HALF_TURN else 0f),
            )
        }
    }
}

/** Victoires, place moyenne et moyenne par manche, côte à côte. */
@Composable
private fun KeyFigures(stats: GameStats) {
    val figures = listOf(
        ratio(stats.wins, stats.results.size) to Res.string.stats_wins,
        average(stats.averagePlace) to Res.string.stats_average_place,
        average(stats.roundScores?.mean) to Res.string.stats_per_round,
    )
    Row(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 16.dp)) {
        figures.forEach { (value, label) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(value, style = ScoreTextStyle.copy(fontSize = 22.sp))
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private const val HALF_TURN = 180f
