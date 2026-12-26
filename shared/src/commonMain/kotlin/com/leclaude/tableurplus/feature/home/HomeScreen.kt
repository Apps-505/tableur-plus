package com.leclaude.tableurplus.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.skyjo.setup.endLabel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.app_name
import com.leclaude.tableurplus.resources.game_target
import com.leclaude.tableurplus.resources.home_first_text
import com.leclaude.tableurplus.resources.home_first_title
import com.leclaude.tableurplus.resources.home_in_progress
import com.leclaude.tableurplus.resources.home_new_game
import com.leclaude.tableurplus.resources.home_no_round
import com.leclaude.tableurplus.resources.home_rank
import com.leclaude.tableurplus.resources.home_recent_games
import com.leclaude.tableurplus.resources.home_resume
import com.leclaude.tableurplus.resources.ic_add
import com.leclaude.tableurplus.resources.players_count
import com.leclaude.tableurplus.resources.rounds_count
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.ScoreBar
import com.leclaude.tableurplus.ui.components.playerColor
import com.leclaude.tableurplus.ui.format.leadersText
import com.leclaude.tableurplus.ui.format.relativeDate
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.format.winnersText
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Long
import kotlin.String
import kotlin.Unit

@Composable
fun HomeRoute(
    onNewGame: () -> Unit,
    onOpenGame: (PlayableGame, Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(state, onNewGame, onOpenGame, modifier)
}

/** Accueil : partie en cours, nouvelle partie, dernières parties. */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onNewGame: () -> Unit,
    onOpenGame: (PlayableGame, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "title") {
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (state.loading) return@LazyColumn
        if (state.currentGame == null && state.recentGames.isEmpty()) {
            item(key = "first") { FirstGame(onNewGame) }
            return@LazyColumn
        }
        state.currentGame?.let { game ->
            item(key = "current") { CurrentGameCard(game, state.now, onOpen = { onOpenGame(game.game, game.gameId) }) }
        }
        item(key = "new") { NewGameButton(onNewGame) }
        if (state.recentGames.isNotEmpty()) {
            item(key = "recentTitle") {
                Text(
                    text = stringResource(Res.string.home_recent_games),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            items(state.recentGames, key = { it.gameId }) { game ->
                RecentGameCard(game, state.now, onOpen = { onOpenGame(game.game, game.gameId) })
            }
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
                Text(
                    text = stringResource(game.game.label),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.primary,
                    modifier = Modifier.semantics { heading() },
                )
            }
            HorizontalDivider(color = colors.onPrimaryContainer.copy(alpha = 0.25f))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { game.players.forEach { PlayerLine(it) } }
            Text(
                text = relativeDate(game.savedAt, now) + " · " + endText(game.end),
                style = MaterialTheme.typography.bodyMedium,
            )
            ActionButton(stringResource(Res.string.home_resume), onOpen, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun endText(end: HomeEnd): String = when (end) {
    is HomeEnd.Papayoo -> stringResource(Res.string.game_target, end.target)
    is HomeEnd.Skyjo -> endLabel(end.end)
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

@Composable
private fun RecentGameCard(game: RecentGameUi, now: Long, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val names = game.leaders.map { it.name }
    Card(onClick = onOpen, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GameIcon(game.game)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        names.isEmpty() -> stringResource(Res.string.home_no_round)
                        game.finished -> winnersText(names)
                        else -> leadersText(names)
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = pluralStringResource(Res.plurals.players_count, game.playerCount, game.playerCount) +
                        " · " + pluralStringResource(Res.plurals.rounds_count, game.roundsPlayed, game.roundsPlayed),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = relativeDate(game.savedAt, now),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            if (game.finished) {
                Row(horizontalArrangement = Arrangement.spacedBy(-WinnersOverlap)) {
                    game.leaders.forEachIndexed { index, winner ->
                        // Chaque pastille passe devant la suivante : les couronnes restent entières.
                        val front = Modifier.zIndex(-index.toFloat())
                        PlayerAvatar(winner.name, winner.colorIndex, front, size = 44.dp, winner = true)
                    }
                }
            } else {
                Text(
                    text = stringResource(Res.string.home_in_progress),
                    color = colors.onPrimary,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .background(colors.primary, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
    }
}

private val rankColors = listOf(Color(0xFFF5C542), Color(0xFFC9D1D9), Color(0xFFD9945B))

/** Recouvrement des pastilles quand plusieurs joueurs gagnent. */
private val WinnersOverlap = 10.dp
private val RankText = Color(0xFF1B1F1D)
