package com.leclaude.tableurplus.feature.players

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.games_count
import com.leclaude.tableurplus.resources.ic_add
import com.leclaude.tableurplus.resources.ic_edit
import com.leclaude.tableurplus.resources.players_add
import com.leclaude.tableurplus.resources.players_edit
import com.leclaude.tableurplus.resources.players_empty_text
import com.leclaude.tableurplus.resources.players_empty_title
import com.leclaude.tableurplus.resources.players_no_game
import com.leclaude.tableurplus.resources.players_title
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlayersRoute(modifier: Modifier = Modifier, viewModel: PlayersViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PlayersScreen(state = state, onOpenEditor = viewModel::openEditor, modifier = modifier)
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

/** Joueurs connus, par ordre alphabétique. Toucher un joueur ou son stylo ouvre sa modification. */
@Composable
fun PlayersScreen(state: PlayersUiState, onOpenEditor: (PlayerEditor) -> Unit, modifier: Modifier = Modifier) {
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
        if (state.players.isEmpty() && !state.loading) {
            NoPlayers(Modifier.weight(1f))
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(state.players, key = { it.id.value }) { player ->
                    PlayerCard(player, onEdit = { onOpenEditor(PlayerEditor.Edit(player)) })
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

// À l'étape 4, toucher la carte ouvrira les statistiques du joueur ; le stylo gardera la modification.
@Composable
private fun PlayerCard(player: PlayerRowUi, onEdit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(onClick = onEdit, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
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
                    text = gamesPlayed(player.gamesPlayed),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            IconButton(onClick = onEdit) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(colors.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_edit),
                        contentDescription = stringResource(Res.string.players_edit, player.name),
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun gamesPlayed(count: Int): String = if (count ==
    0
) {
    stringResource(Res.string.players_no_game)
} else {
    pluralStringResource(Res.plurals.games_count, count, count)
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
