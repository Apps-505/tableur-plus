package com.leclaude.tableurplus.feature.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.feature.gamelist.GameListItem
import com.leclaude.tableurplus.feature.gamelist.GameOutcome
import com.leclaude.tableurplus.feature.gamelist.gameTitle
import com.leclaude.tableurplus.feature.gamelist.settingsText
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.history_collapsed
import com.leclaude.tableurplus.resources.history_duplicate
import com.leclaude.tableurplus.resources.history_expanded
import com.leclaude.tableurplus.resources.history_open
import com.leclaude.tableurplus.resources.ic_expand
import com.leclaude.tableurplus.resources.players_count
import com.leclaude.tableurplus.resources.rounds_count
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.format.relativeDate
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean
import kotlin.Long
import kotlin.Unit
import kotlin.collections.List

/** Partie de l'historique ; dépliée : scores de tous les joueurs, réglages et boutons. */
@Composable
internal fun HistoryCard(
    game: HistoryGameUi,
    now: Long,
    open: Boolean,
    onToggle: () -> Unit,
    actions: HistoryActions,
) {
    val item = game.item
    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Summary(item, now, open, onToggle)
        if (open) {
            Column(
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PlayerScores(game.players)
                Text(
                    text = settingsText(game.settings),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton(
                        label = stringResource(Res.string.history_open),
                        onClick = { actions.onOpen(item.game, item.gameId) },
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryButton(
                        label = stringResource(Res.string.history_duplicate),
                        onClick = { actions.onDuplicate(item.game, item.gameId) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun Summary(item: GameListItem, now: Long, open: Boolean, onToggle: () -> Unit) {
    val state = stringResource(if (open) Res.string.history_expanded else Res.string.history_collapsed)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = state },
    ) {
        // Petit téléphone : « En cours » passe à côté du titre, pour laisser la largeur aux lignes du dessous.
        val besideTitle = maxWidth < NarrowCard && !item.finished
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GameIcon(item.game)
            SummaryText(item, now, besideTitle, Modifier.weight(1f))
            if (!besideTitle) GameOutcome(item, size = 44.dp)
            Icon(
                painter = painterResource(Res.drawable.ic_expand),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(if (open) HALF_TURN else 0f),
            )
        }
    }
}

@Composable
private fun SummaryText(item: GameListItem, now: Long, withOutcome: Boolean, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(gameTitle(item), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            if (withOutcome) GameOutcome(item, size = 44.dp)
        }
        Text(
            text = pluralStringResource(Res.plurals.players_count, item.playerCount, item.playerCount) +
                " · " + pluralStringResource(Res.plurals.rounds_count, item.roundsPlayed, item.roundsPlayed),
            style = MaterialTheme.typography.bodySmall,
            color = color,
        )
        Text(relativeDate(item.savedAt, now), style = MaterialTheme.typography.bodySmall, color = color)
    }
}

/** Icône, score et nom de chaque joueur, dans l'ordre du classement. */
@Composable
private fun PlayerScores(players: List<HistoryPlayerUi>) {
    // Une ligne jusqu'à 5 joueurs, sinon deux lignes : 3 + 3, 4 + 3 ou 4 + 4.
    val perRow = if (players.size <= ONE_ROW) players.size.coerceAtLeast(1) else (players.size + 1) / 2
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        players.chunked(perRow).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { player ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clearAndSetSemantics { contentDescription = "${player.name} : ${score(player.total)}" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PlayerAvatar(player.name, player.colorIndex, size = 38.dp, winner = player.winner)
                        Text(
                            text = score(player.total),
                            style = ScoreTextStyle.copy(fontSize = 18.sp),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                // Dernière ligne incomplète : mêmes colonnes que la première.
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private val NarrowCard = 340.dp
private const val ONE_ROW = 5
private const val HALF_TURN = 180f
