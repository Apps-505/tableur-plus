package com.leclaude.tableurplus.feature.gamelist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.history_collapsed
import com.leclaude.tableurplus.resources.history_expanded
import com.leclaude.tableurplus.resources.ic_expand
import com.leclaude.tableurplus.resources.players_count
import com.leclaude.tableurplus.resources.rounds_count
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.components.ScoreBar
import com.leclaude.tableurplus.ui.components.playerColor
import com.leclaude.tableurplus.ui.format.relativeDate
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Joueur d'une partie dépliée, dans l'ordre du classement. [progress] : voir [RankedPlayer]. */
data class GameRowPlayerUi(
    val name: String,
    val colorIndex: Int,
    val total: Int,
    val winner: Boolean,
    val progress: Float?,
)

/** Partie d'une liste : la ligne visible, puis ce qui se déplie. */
data class GameRowUi(val item: GameListItem, val players: List<GameRowPlayerUi>, val settings: GameSettingsUi) {
    companion object {
        fun of(game: GameSummary, names: Map<PlayerId, String>) = GameRowUi(
            item = game.toListItem(names),
            players = game.ranking.map {
                GameRowPlayerUi(
                    name = names[it.player].orEmpty(),
                    colorIndex = game.everyone.indexOf(it.player),
                    total = it.total,
                    winner = game.finished && it.player in game.winners,
                    progress = it.progress,
                )
            },
            settings = game.settings,
        )
    }
}

/**
 * Partie de l'historique ou d'une série ; dépliée : scores de tous les joueurs, réglages et [buttons].
 *
 * @param prefix numéro de la partie dans sa série, devant le titre.
 */
@Composable
internal fun GameRow(
    game: GameRowUi,
    now: Long,
    open: Boolean,
    onToggle: () -> Unit,
    prefix: String? = null,
    buttons: @Composable () -> Unit,
) {
    Column {
        Summary(game.item, now, open, onToggle, prefix)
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
                buttons()
            }
        }
    }
}

@Composable
private fun Summary(item: GameListItem, now: Long, open: Boolean, onToggle: () -> Unit, prefix: String?) {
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
            GameLines(item, now, Modifier.weight(1f), prefix, withOutcome = besideTitle)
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

/** Résultat, joueurs et manches, date. [withOutcome] : « En cours » à côté du titre. */
@Composable
internal fun GameLines(
    item: GameListItem,
    now: Long,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    withOutcome: Boolean = false,
) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = listOfNotNull(prefix, gameTitle(item)).joinToString(" · "),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
            )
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

/** Un joueur par ligne, dans l'ordre du classement, avec la barre de l'accueil. */
@Composable
private fun PlayerScores(players: List<GameRowPlayerUi>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { players.forEach { PlayerLine(it) } }
}

@Composable
private fun PlayerLine(player: GameRowPlayerUi) {
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = "${player.name} : ${score(player.total)}" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlayerAvatar(player.name, player.colorIndex, size = 36.dp, winner = player.winner)
        PlayerName(player.name, MaterialTheme.typography.titleSmall, Modifier.weight(1f))
        player.progress?.let {
            ScoreBar(
                progress = it,
                color = playerColor(player.colorIndex),
                track = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.width(66.dp),
            )
        }
        Text(
            text = score(player.total),
            style = ScoreTextStyle.copy(fontSize = 18.sp),
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 40.dp),
        )
    }
}

private val NarrowCard = 340.dp
private const val HALF_TURN = 180f
