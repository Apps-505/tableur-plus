package com.leclaude.tableurplus.feature.players

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.ranking.RankingCard
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.games_count
import com.leclaude.tableurplus.resources.ic_add
import com.leclaude.tableurplus.resources.players_add
import com.leclaude.tableurplus.resources.players_edit
import com.leclaude.tableurplus.resources.players_empty_text
import com.leclaude.tableurplus.resources.players_empty_title
import com.leclaude.tableurplus.resources.players_no_game
import com.leclaude.tableurplus.resources.players_title
import com.leclaude.tableurplus.resources.wins_count
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.PenButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.String
import kotlin.Unit

@Composable
fun PlayersRoute(
    onOpenStats: (PlayerId) -> Unit,
    onOpenRanking: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayersViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PlayersScreen(
        state = state,
        onOpenEditor = viewModel::openEditor,
        onOpenStats = onOpenStats,
        onOpenRanking = onOpenRanking,
        modifier = modifier,
    )
    PlayerEditorWindow(state, viewModel)
}

/** Fenêtre d'ajout ou de modification ouverte, s'il y en a une. */
@Composable
internal fun PlayerEditorWindow(state: PlayersUiState, viewModel: PlayersViewModel) {
    when (val editor = state.editor) {
        null -> Unit

        PlayerEditor.New -> NewPlayerDialog(
            error = state.nameError,
            onConfirm = viewModel::addPlayer,
            onDismiss = viewModel::closeEditor,
        )

        is PlayerEditor.Edit -> EditPlayerSheet(
            player = editor.player,
            error = state.nameError,
            onSave = { name, icon -> viewModel.updatePlayer(editor.player.id, name, icon) },
            onDelete = { viewModel.deletePlayer(editor.player.id) },
            onDismiss = viewModel::closeEditor,
        )
    }
}

/**
 * Classement, puis joueurs connus, par ordre alphabétique.
 * Toucher un joueur ouvre ses statistiques ; son stylo, sa modification.
 */
@Composable
fun PlayersScreen(
    state: PlayersUiState,
    onOpenEditor: (PlayerEditor) -> Unit,
    onOpenStats: (PlayerId) -> Unit,
    onOpenRanking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(Res.string.players_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        state.rankingLeaders?.let { RankingCard(it, onOpen = onOpenRanking) }
        if (state.players.isEmpty() && !state.loading) {
            NoPlayers(Modifier.weight(1f))
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(state.players, key = { it.id.value }) { player ->
                    PlayerCard(
                        player = player,
                        onOpen = { onOpenStats(player.id) },
                        onEdit = { onOpenEditor(PlayerEditor.Edit(player)) },
                    )
                }
            }
        }
        MainButton(
            label = stringResource(Res.string.players_add),
            onClick = { onOpenEditor(PlayerEditor.New) },
            icon = Res.drawable.ic_add,
        )
    }
}

@Composable
private fun PlayerCard(player: PlayerRowUi, onOpen: () -> Unit, onEdit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(onClick = onOpen, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PlayerAvatar(player.name, player.colorIndex, size = 48.dp, icon = player.icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = gamesAndWins(player),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            PenButton(stringResource(Res.string.players_edit, player.name), onClick = onEdit)
        }
    }
}

/** « 12 parties · 3 victoires », ou « Aucune partie ». */
@Composable
private fun gamesAndWins(player: PlayerRowUi): String {
    if (player.gamesPlayed == 0) return stringResource(Res.string.players_no_game)
    return pluralStringResource(Res.plurals.games_count, player.gamesPlayed, player.gamesPlayed) +
        " · " + pluralStringResource(Res.plurals.wins_count, player.wins, player.wins)
}

@Composable
private fun NoPlayers(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PlayerIcons.find(EMPTY_ICON)?.let {
            Image(painterResource(it.drawable), contentDescription = null, modifier = Modifier.size(96.dp))
        }
        Text(stringResource(Res.string.players_empty_title), style = MaterialTheme.typography.titleLarge)
        Text(
            text = stringResource(Res.string.players_empty_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private const val EMPTY_ICON = "fox"
