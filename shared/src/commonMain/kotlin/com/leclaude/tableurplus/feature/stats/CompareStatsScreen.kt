package com.leclaude.tableurplus.feature.stats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.stats_average_place_is
import com.leclaude.tableurplus.resources.stats_column_games
import com.leclaude.tableurplus.resources.stats_column_place
import com.leclaude.tableurplus.resources.stats_column_share
import com.leclaude.tableurplus.resources.stats_column_wins
import com.leclaude.tableurplus.resources.stats_finished_games
import com.leclaude.tableurplus.resources.stats_mean
import com.leclaude.tableurplus.resources.stats_open_player
import com.leclaude.tableurplus.resources.stats_percent
import com.leclaude.tableurplus.resources.stats_players_of_game
import com.leclaude.tableurplus.resources.stats_title
import com.leclaude.tableurplus.resources.wins_count
import com.leclaude.tableurplus.ui.components.HeaderInfo
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.components.ScoreBar
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.components.playerColor
import com.leclaude.tableurplus.ui.format.decimal
import com.leclaude.tableurplus.ui.format.percent
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.games.ShownGame
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Int
import kotlin.String
import kotlin.Unit
import kotlin.collections.List

@Composable
fun CompareStatsRoute(
    onBack: () -> Unit,
    onOpenPlayer: (PlayerId, ShownGame?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CompareStatsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.found) { if (!state.found) onBack() }
    CompareStatsScreen(
        state = state,
        onBack = onBack,
        onSelect = viewModel::select,
        onOpenPlayer = { onOpenPlayer(it, state.selected) },
        modifier = modifier,
    )
}

/** Joueurs d'une partie côte à côte : victoires et places, puis moyenne par manche à chaque jeu. */
@Composable
fun CompareStatsScreen(
    state: CompareStatsUiState,
    onBack: () -> Unit,
    onSelect: (ShownGame?) -> Unit,
    onOpenPlayer: (PlayerId) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.loading) return
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = stringResource(Res.string.stats_title),
                onBack = onBack,
                subtitle = { HeaderInfo(stringResource(Res.string.stats_players_of_game)) },
            )
        }
        item(key = "games") { StatsGameChoice(state.choices, state.selected, onSelect) }
        item(key = "players") { PlayersTable(state.players, onOpenPlayer) }
        items(state.means, key = { it.game.key }) { MeansCard(it) }
    }
}

@Composable
private fun PlayersTable(players: List<ComparedPlayerUi>, onOpenPlayer: (PlayerId) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 10.dp)) {
            // Les titres sont lus avec chaque ligne.
            Row(modifier = Modifier.padding(horizontal = 14.dp).clearAndSetSemantics {}) {
                Spacer(Modifier.weight(1f))
                listOf(
                    Res.string.stats_column_games to GAMES_WIDTH,
                    Res.string.stats_column_wins to WINS_WIDTH,
                    Res.string.stats_column_share to SHARE_WIDTH,
                    Res.string.stats_column_place to PLACE_WIDTH,
                ).forEach { (title, width) ->
                    Text(
                        text = stringResource(title),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.width(width.dp),
                    )
                }
            }
            players.forEach { PlayerLine(it, onOpen = { onOpenPlayer(it.player.id) }) }
            Text(
                text = stringResource(Res.string.stats_open_player),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun PlayerLine(line: ComparedPlayerUi, onOpen: () -> Unit) {
    val summary = line.summary
    val games = summary.places.size
    val place = average(summary.average)
    val description = listOf(
        line.player.name,
        pluralStringResource(Res.plurals.wins_count, summary.wins, summary.wins) + " " +
            pluralStringResource(Res.plurals.stats_finished_games, games, games),
        stringResource(Res.string.stats_average_place_is, place),
    ).joinToString(", ")
    Row(
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = description }
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerAvatar(line.player.name, line.player.colorIndex, icon = line.player.icon)
        PlayerName(line.player.name, MaterialTheme.typography.titleSmall, Modifier.weight(1f).padding(start = 8.dp))
        val share = if (games == 0) place else stringResource(Res.string.stats_percent, percent(summary.wins, games))
        Figure(games.toString(), GAMES_WIDTH)
        Figure(summary.wins.toString(), WINS_WIDTH, FontWeight.Bold)
        Figure(share, SHARE_WIDTH)
        Figure(place, PLACE_WIDTH)
    }
}

@Composable
private fun Figure(text: String, width: Int, weight: FontWeight = FontWeight.Normal) = Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    fontWeight = weight,
    textAlign = TextAlign.End,
    maxLines = 1,
    modifier = Modifier.width(width.dp),
)

/** Moyennes par manche à un jeu : la barre la plus longue est la moyenne la plus haute. */
@Composable
private fun MeansCard(means: RoundMeansUi) {
    val highest = means.means.maxOf { it.mean }
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GameIcon(means.game, size = 28.dp)
                Text(
                    text = stringResource(Res.string.stats_mean),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            means.means.forEach { (player, mean) ->
                Row(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PlayerAvatar(player.name, player.colorIndex, size = 28.dp, icon = player.icon)
                    PlayerName(player.name, MaterialTheme.typography.bodyMedium, Modifier.width(NAME_WIDTH.dp))
                    ScoreBar(
                        progress = if (highest > 0) (mean / highest).toFloat().coerceIn(0f, 1f) else 0f,
                        color = playerColor(player.colorIndex),
                        track = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Figure(decimal(mean), PLACE_WIDTH, FontWeight.Bold)
                }
            }
        }
    }
}

private const val GAMES_WIDTH = 46
private const val WINS_WIDTH = 38
private const val SHARE_WIDTH = 50
private const val PLACE_WIDTH = 44
private const val NAME_WIDTH = 76
