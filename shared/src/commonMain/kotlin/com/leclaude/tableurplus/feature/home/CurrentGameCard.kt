package com.leclaude.tableurplus.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.feature.gamelist.endText
import com.leclaude.tableurplus.feature.series.SeriesPlaceUi
import com.leclaude.tableurplus.feature.series.seriesPlaceText
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_replay
import com.leclaude.tableurplus.resources.game_details
import com.leclaude.tableurplus.resources.ic_replay
import com.leclaude.tableurplus.resources.home_rank
import com.leclaude.tableurplus.resources.home_resume
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.ScoreBar
import com.leclaude.tableurplus.ui.components.playerColor
import com.leclaude.tableurplus.ui.format.relativeDate
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.Long

/** Partie en cours : jeu, joueurs et scores, date et cible, « Reprendre ». */
@Composable
internal fun CurrentGameCard(game: CurrentGameUi, now: Long, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(colors.primaryContainer, colors.onPrimaryContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GameIcon(game.game, described = false)
                Column {
                    Text(
                        text = stringResource(game.game.label),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.primary,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (game.winners.isNotEmpty() && Proto.home == "A") {
                        Text(com.leclaude.tableurplus.ui.format.winnersText(game.winners), style = MaterialTheme.typography.titleMedium)
                    }
                    if (game.series.isNotEmpty()) SeriesLine(game.series)
                }
            }
            HorizontalDivider(color = colors.onPrimaryContainer.copy(alpha = 0.25f))
            if (game.winners.isEmpty() || Proto.home == "A") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { game.players.forEach { PlayerLine(it, it.name in game.winners) } }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    game.players.filter { it.name in game.winners }.forEach { PlayerAvatar(it.name, it.colorIndex, size = 52.dp, winner = true) }
                    Text(com.leclaude.tableurplus.ui.format.winnersText(game.winners), style = MaterialTheme.typography.headlineSmall)
                }
            }
            Text(
                text = relativeDate(game.savedAt, now) + " · " + endText(game.settings),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (game.winners.isEmpty()) {
                ActionButton(stringResource(Res.string.home_resume), onOpen, Modifier.fillMaxWidth())
            } else {
                val icon = Res.drawable.ic_replay
                val replay = stringResource(Res.string.game_replay)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (Proto.home == "C") {
                        com.leclaude.tableurplus.ui.components.MainButton(replay, {}, icon = icon)
                    } else {
                        ActionButton(replay, {}, Modifier.weight(1f), icon = icon)
                        com.leclaude.tableurplus.ui.components.SecondaryButton(stringResource(Res.string.game_details), onOpen, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** « Réveillon · partie 3 », ou les noms seuls s'il y a plusieurs séries. */
@Composable
private fun SeriesLine(series: List<SeriesPlaceUi>) {
    Text(
        text = series.singleOrNull()?.let { seriesPlaceText(it) } ?: series.joinToString(", ") { it.name },
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Joueur de la partie en cours : icône et rang, nom, barre vers la cible ou la limite, score. */
@Composable
private fun PlayerLine(player: HomePlayerUi, winner: Boolean) {
    val rank = player.badge?.let { ", " + stringResource(Res.string.home_rank, it) }.orEmpty()
    Row(
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = "${player.name} : ${score(player.total)}$rank"
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box {
            PlayerAvatar(player.name, player.colorIndex, size = 44.dp, winner = winner)
            player.badge?.let { RankBadge(it, Modifier.align(Alignment.BottomEnd)) }
        }
        BasicText(
            text = player.name,
            modifier = Modifier.weight(1f),
            style = ScoreTextStyle.copy(color = LocalContentColor.current),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 20.sp, stepSize = 0.5.sp),
        )
        player.progress?.let {
            ScoreBar(
                progress = it,
                color = playerColor(player.colorIndex),
                track = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(76.dp),
            )
        }
        Text(
            text = score(player.total),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 34.dp),
        )
    }
}

/** Rang 1, 2 ou 3, or, argent ou bronze, à cheval sur le bord de la pastille. */
@Composable
private fun RankBadge(rank: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .offset(x = 6.dp, y = 3.dp)
            .size(22.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            .padding(2.dp)
            .background(rankColors[rank - 1], CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(rank.toString(), color = RankText, style = ScoreTextStyle.copy(fontSize = 12.sp, lineHeight = 12.sp))
    }
}

private val rankColors = listOf(Color(0xFFF5C542), Color(0xFFC9D1D9), Color(0xFFD9945B))

private val RankText = Color(0xFF1B1F1D)
