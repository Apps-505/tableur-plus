package com.leclaude.tableurplus.feature.ranking

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.stats.PlayerRanking
import com.leclaude.tableurplus.domain.stats.PlayerRecord
import com.leclaude.tableurplus.domain.stats.RankingSort
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.games_count
import com.leclaude.tableurplus.resources.home_rank
import com.leclaude.tableurplus.resources.ranking_column_share
import com.leclaude.tableurplus.resources.ranking_column_wins
import com.leclaude.tableurplus.resources.ranking_unranked
import com.leclaude.tableurplus.resources.series_games_out_of
import com.leclaude.tableurplus.resources.stats_average_place_is
import com.leclaude.tableurplus.resources.stats_column_games
import com.leclaude.tableurplus.resources.stats_column_place
import com.leclaude.tableurplus.resources.stats_finished_games
import com.leclaude.tableurplus.resources.stats_percent
import com.leclaude.tableurplus.resources.wins_count
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.format.decimal
import com.leclaude.tableurplus.ui.format.percent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Unit

/** Joueurs classés, puis non classés. Glisser vers la gauche remplace le nombre de parties par la place moyenne. */
@Composable
internal fun RankingTable(state: RankingUiState, onOpenPlayer: (PlayerId) -> Unit) {
    val slide = rememberScrollState()
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 10.dp)) {
            if (state.ranked.isNotEmpty()) {
                Column(
                    modifier = Modifier.scrollable(
                        state = slide,
                        orientation = Orientation.Horizontal,
                        reverseDirection = true,
                        flingBehavior = remember(slide) { WholeColumn(slide) },
                    ),
                ) {
                    Titles(state.choice.sort, slide)
                    state.ranked.forEach { ranked ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        RankedLine(ranked, state.choice.sort, slide, onOpen = { onOpenPlayer(ranked.player.id) })
                    }
                    SlideMark(slide)
                }
                if (state.unranked.isNotEmpty()) HorizontalDivider()
            }
            if (state.unranked.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.ranking_unranked, PlayerRanking.MIN_GAMES),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp).semantics { heading() },
                )
                state.unranked.forEach { UnrankedLine(it, onOpen = { onOpenPlayer(it.player.id) }) }
            }
        }
    }
}

/** Titres, lus avec chaque ligne. Toucher le dernier change aussi de colonne : une souris ne fait pas glisser. */
@Composable
private fun Titles(sort: RankingSort, slide: ScrollState) {
    val scope = rememberCoroutineScope()
    val style = MaterialTheme.typography.labelSmall
    Row(
        modifier = Modifier.padding(horizontal = 14.dp).clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.weight(1f))
        val title = when (sort) {
            RankingSort.SHARE -> Res.string.ranking_column_share
            RankingSort.WINS -> Res.string.ranking_column_wins
        }
        Figure(stringResource(title), ScoreWidth, style)
        Box(
            modifier = Modifier.clickable {
                scope.launch { slide.animateScrollTo(if (slide.value == 0) slide.maxValue else 0) }
            },
        ) {
            SlidingCells(
                slide = slide,
                games = stringResource(Res.string.stats_column_games),
                place = stringResource(Res.string.stats_column_place),
                style = style,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun RankedLine(ranked: RankedPlayerUi, sort: RankingSort, slide: ScrollState, onOpen: () -> Unit) {
    val (place, player, record) = ranked
    val averagePlace = decimal(record.averagePlace)
    val description = listOf(
        player.name,
        stringResource(Res.string.home_rank, place),
        winShare(record),
        pluralStringResource(Res.plurals.wins_count, record.wins, record.wins) + " " +
            pluralStringResource(Res.plurals.stats_finished_games, record.games, record.games),
        stringResource(Res.string.stats_average_place_is, averagePlace),
    ).joinToString(", ")
    Row(
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = description }
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = place.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            modifier = Modifier.width(22.dp),
        )
        PlayerAvatar(player.name, player.colorIndex, size = 30.dp, icon = player.icon)
        PlayerName(player.name, MaterialTheme.typography.titleSmall, Modifier.weight(1f).padding(start = 8.dp))
        Score(record, sort)
        SlidingCells(slide, record.games.toString(), averagePlace, MaterialTheme.typography.bodyMedium)
    }
}

/** « 38 % (9) » ou « 9 (38 %) » : ce qui fait le classement d'abord, en gras. */
@Composable
private fun Score(record: PlayerRecord, sort: RankingSort) {
    val share = winShare(record)
    val wins = record.wins.toString()
    val (main, other) = when (sort) {
        RankingSort.SHARE -> share to wins
        RankingSort.WINS -> wins to share
    }
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(main) }
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(" ($other)") }
        },
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = Modifier.width(ScoreWidth),
    )
}

/** Joueur sans rang : « 3 parties sur 5 ». */
@Composable
private fun UnrankedLine(unranked: UnrankedPlayerUi, onOpen: () -> Unit) {
    val player = unranked.player
    val games = pluralStringResource(Res.plurals.games_count, unranked.games, unranked.games)
    Row(
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerAvatar(player.name, player.colorIndex, size = 30.dp, icon = player.icon)
        PlayerName(player.name, MaterialTheme.typography.titleSmall, Modifier.weight(1f).padding(horizontal = 10.dp))
        Text(
            text = stringResource(Res.string.series_games_out_of, games, PlayerRanking.MIN_GAMES),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** « 38 % ». */
@Composable
internal fun winShare(record: PlayerRecord): String =
    stringResource(Res.string.stats_percent, percent(record.wins, record.games))

private val ScoreWidth = 88.dp
