package com.leclaude.tableurplus.feature.home

import androidx.compose.foundation.Image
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.leclaude.tableurplus.feature.backup.BackupActions
import com.leclaude.tableurplus.feature.backup.BackupUiState
import com.leclaude.tableurplus.feature.backup.ReminderCard
import com.leclaude.tableurplus.feature.backup.RestoreCard
import com.leclaude.tableurplus.feature.gamelist.endText
import com.leclaude.tableurplus.feature.series.SeriesPlaceUi
import com.leclaude.tableurplus.feature.series.seriesPlaceText
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.app_name
import com.leclaude.tableurplus.resources.home_first_text
import com.leclaude.tableurplus.resources.home_first_title
import com.leclaude.tableurplus.resources.home_new_game
import com.leclaude.tableurplus.resources.home_rank
import com.leclaude.tableurplus.resources.home_resume
import com.leclaude.tableurplus.resources.ic_add
import com.leclaude.tableurplus.resources.ic_more
import com.leclaude.tableurplus.resources.settings_title
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.ScoreBar
import com.leclaude.tableurplus.ui.components.playerColor
import com.leclaude.tableurplus.ui.format.relativeDate
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Accueil : partie en cours, nouvelle partie, dernières parties ; proposition de restauration ou rappel. */
@Composable
fun HomeScreen(
    state: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    backup: BackupUiState = BackupUiState(),
    backupActions: BackupActions = BackupActions(),
) {
    val recent = state.recentGames
    Box(modifier = modifier) {
        FittingPage(
            rows = recent.size,
            main = { MainPart(state, actions, backup, backupActions) },
            lines = { count ->
                RecentGames(recent.take(count), state.now, onOpen = { actions.onOpenGame(it.game, it.gameId) })
            },
        )
    }
}

/** Titre, partie en cours et « Nouvelle partie », ou invitation à jouer s'il n'y a aucune partie. */
@Composable
private fun MainPart(state: HomeUiState, actions: HomeActions, backup: BackupUiState, backupActions: BackupActions) {
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Title(actions.onSettings)
        if (state.loading) return@Column
        val current = state.currentGame
        if (current == null && state.recentGames.isEmpty()) {
            if (backup.restoreOffer) RestoreCard(backup.busy, backupActions)
            FirstGame(actions.onNewGame)
        } else {
            current?.let { CurrentGameCard(it, state.now, onOpen = { actions.onOpenGame(it.game, it.gameId) }) }
            NewGameButton(actions.onNewGame)
            backup.reminder?.let { ReminderCard(it, backup.busy, backupActions) }
        }
    }
}

/** Nom de l'appli, et menu ⋮ qui ouvre les réglages. */
@Composable
private fun Title(onSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(Res.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        IconButton(onClick = onSettings, modifier = Modifier.offset(x = 12.dp)) {
            Icon(
                painter = painterResource(Res.drawable.ic_more),
                contentDescription = stringResource(Res.string.settings_title),
            )
        }
    }
}

@Composable
private fun NewGameButton(onNewGame: () -> Unit) {
    MainButton(stringResource(Res.string.home_new_game), onClick = onNewGame, icon = Res.drawable.ic_add)
}

/** Accueil sans aucune partie : illustration, explication et bouton. */
@Composable
private fun FirstGame(onNewGame: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf("fox" to 64.dp, "crown" to 96.dp, "octopus" to 64.dp).forEach { (icon, size) ->
                PlayerIcons.find(icon)?.let { Image(painterResource(it.drawable), null, Modifier.size(size)) }
            }
        }
        Text(stringResource(Res.string.home_first_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(Res.string.home_first_text),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        NewGameButton(onNewGame)
    }
}

@Composable
private fun CurrentGameCard(game: CurrentGameUi, now: Long, onOpen: () -> Unit) {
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
                    if (game.series.isNotEmpty()) SeriesLine(game.series)
                }
            }
            HorizontalDivider(color = colors.onPrimaryContainer.copy(alpha = 0.25f))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { game.players.forEach { PlayerLine(it) } }
            Text(
                text = relativeDate(game.savedAt, now) + " · " + endText(game.settings),
                style = MaterialTheme.typography.bodyMedium,
            )
            ActionButton(stringResource(Res.string.home_resume), onOpen, Modifier.fillMaxWidth())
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
