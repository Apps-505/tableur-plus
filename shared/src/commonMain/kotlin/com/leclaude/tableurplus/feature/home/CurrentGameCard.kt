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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.home_rank
import com.leclaude.tableurplus.resources.home_resume
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.ScoreBar
import com.leclaude.tableurplus.ui.components.playerColor
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.Long

/** Partie en cours : jeu, joueurs et scores, date et cible, « Reprendre ». */
@Composable
internal fun CurrentGameCard(game: CurrentGameUi, now: Long, onOpen: () -> Unit) {
    LastGameCard(game.game, game.series, game.savedAt, game.settings, now, content = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { game.players.forEach { PlayerLine(it) } }
    }) {
        ActionButton(stringResource(Res.string.home_resume), onOpen, Modifier.fillMaxWidth())
    }
}

/** Joueur de la partie en cours : icône et rang, nom, barre vers la cible ou la limite, score. */
@Composable
private fun PlayerLine(player: HomePlayerUi) {
    val rank = player.badge?.let { ", " + stringResource(Res.string.home_rank, it) }.orEmpty()
    Row(
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = "${player.name} : ${score(player.total)}$rank"
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box {
            PlayerAvatar(player.name, player.colorIndex, size = 44.dp)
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
