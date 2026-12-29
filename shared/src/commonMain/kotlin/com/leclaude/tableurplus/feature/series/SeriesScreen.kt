package com.leclaude.tableurplus.feature.series

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.feature.game.ConfirmDialog
import com.leclaude.tableurplus.feature.gamelist.GameLines
import com.leclaude.tableurplus.feature.gamelist.GameListItem
import com.leclaude.tableurplus.feature.gamelist.GameOutcome
import com.leclaude.tableurplus.feature.gamelist.GameRow
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.action_delete
import com.leclaude.tableurplus.resources.action_save
import com.leclaude.tableurplus.resources.game_details
import com.leclaude.tableurplus.resources.games_count
import com.leclaude.tableurplus.resources.history_open
import com.leclaude.tableurplus.resources.ic_add
import com.leclaude.tableurplus.resources.ic_details
import com.leclaude.tableurplus.resources.series_add_count
import com.leclaude.tableurplus.resources.series_add_games
import com.leclaude.tableurplus.resources.series_delete
import com.leclaude.tableurplus.resources.series_delete_text
import com.leclaude.tableurplus.resources.series_delete_title
import com.leclaude.tableurplus.resources.series_game_short
import com.leclaude.tableurplus.resources.series_next_game
import com.leclaude.tableurplus.resources.series_of
import com.leclaude.tableurplus.resources.series_remove_game
import com.leclaude.tableurplus.resources.series_rename
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.DestructiveTextButton
import com.leclaude.tableurplus.ui.components.FormSheet
import com.leclaude.tableurplus.ui.components.HeaderInfo
import com.leclaude.tableurplus.ui.components.HeaderPenButton
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.components.SectionTitle
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SeriesRoute(
    onBack: () -> Unit,
    onNextGame: () -> Unit,
    onOpenGame: (PlayableGame, Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SeriesViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CloseWhenDeleted(state.closed, onBack)
    val actions = SeriesActions(
        onBack = onBack,
        onNextGame = onNextGame,
        onOpenGame = onOpenGame,
        onRemoveGame = viewModel::removeGame,
        onShowPicker = viewModel::showPicker,
        onPick = viewModel::togglePicked,
        onAddPicked = viewModel::addPicked,
        onShowRename = viewModel::showRename,
        onRename = viewModel::rename,
        onDelete = viewModel::delete,
    )
    SeriesScreen(state, actions, modifier)
    val series = state.series ?: return
    state.picked?.let { picked ->
        FormSheet(onDismiss = { actions.onShowPicker(false) }) {
            SeriesGamePicker(series.others, picked, state.now, actions)
        }
    }
    if (state.renaming) {
        SeriesNameDialog(
            title = stringResource(Res.string.series_rename),
            confirm = stringResource(Res.string.action_save),
            onConfirm = actions.onRename,
            onDismiss = { actions.onShowRename(false) },
            initial = series.name,
            error = state.nameError,
        )
    }
}

/** Série : cumul, partie suivante, puis ses parties. [initiallyOpen] : partie dépliée. */
@Composable
fun SeriesScreen(
    state: SeriesUiState,
    actions: SeriesActions,
    modifier: Modifier = Modifier,
    initiallyOpen: Long? = null,
) {
    var open by rememberSaveable { mutableStateOf(initiallyOpen) }
    val series = state.series ?: return
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") { Header(series, actions) }
        item(key = "table") { SeriesTable(series.table) }
        item(key = "next") {
            MainButton(stringResource(Res.string.series_next_game), actions.onNextGame, icon = Res.drawable.ic_add)
        }
        item(key = "games") {
            Card(shape = RoundedCornerShape(18.dp)) {
                series.games.forEachIndexed { index, game ->
                    if (index > 0) HorizontalDivider()
                    val id = game.row.item.gameId
                    GameRow(
                        game = game.row,
                        now = state.now,
                        open = open == id,
                        onToggle = { open = id.takeIf { open != id } },
                        prefix = stringResource(Res.string.series_game_short, game.number),
                    ) { GameButtons(series, game.row.item, actions) }
                }
            }
        }
        if (series.others.isNotEmpty()) {
            item(key = "add") {
                SecondaryButton(
                    label = stringResource(Res.string.series_add_games),
                    onClick = { actions.onShowPicker(true) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "delete") { DeleteSeries(series.name, actions.onDelete) }
    }
}

@Composable
private fun Header(series: SeriesUi, actions: SeriesActions) {
    ScreenHeader(
        title = series.name,
        onBack = actions.onBack,
        icon = { GameIcon(series.game, modifier = Modifier.padding(end = 10.dp), size = 40.dp, described = false) },
        actions = {
            HeaderPenButton(stringResource(Res.string.series_rename), onClick = { actions.onShowRename(true) })
        },
        subtitle = {
            val count = series.games.size
            HeaderInfo(
                stringResource(Res.string.series_of, stringResource(series.game.label)) + " · " +
                    pluralStringResource(Res.plurals.games_count, count, count),
            )
        },
    )
}

/**
 * « Ouvrir », ou « Détails » d'une partie terminée, et « Retirer ». Retirer la seule partie supprimerait la
 * série : confirmation.
 */
@Composable
private fun GameButtons(series: SeriesUi, item: GameListItem, actions: SeriesActions) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionButton(
            label = stringResource(if (item.finished) Res.string.game_details else Res.string.history_open),
            onClick = { actions.onOpenGame(series.game, item.gameId) },
            modifier = Modifier.weight(1f),
            icon = Res.drawable.ic_details.takeIf { item.finished },
        )
        SecondaryButton(
            label = stringResource(Res.string.series_remove_game),
            onClick = { if (series.games.size == 1) confirm = true else actions.onRemoveGame(item.gameId) },
            modifier = Modifier.weight(1f),
        )
    }
    if (confirm) DeleteSeriesDialog(series.name, actions.onDelete, onDismiss = { confirm = false })
}

@Composable
private fun DeleteSeries(name: String, onDelete: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        DestructiveTextButton(stringResource(Res.string.series_delete), onClick = { confirm = true })
    }
    if (confirm) DeleteSeriesDialog(name, onDelete, onDismiss = { confirm = false })
}

@Composable
private fun DeleteSeriesDialog(name: String, onDelete: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(Res.string.series_delete_title, name),
        text = stringResource(Res.string.series_delete_text),
        onDismiss = onDismiss,
    ) {
        DestructiveTextButton(
            label = stringResource(Res.string.action_delete),
            onClick = {
                onDismiss()
                onDelete()
            },
        )
    }
}

/** Contenu du volet « Ajouter des parties déjà jouées ». */
@Composable
fun SeriesGamePicker(games: List<GameListItem>, picked: Set<Long>, now: Long, actions: SeriesActions) {
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionTitle(stringResource(Res.string.series_add_games))
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(games, key = { it.gameId }) { game ->
                CheckCard(checked = game.gameId in picked, onToggle = { actions.onPick(game.gameId) }) {
                    GameLines(game, now, Modifier.weight(1f))
                    GameOutcome(game, size = 40.dp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(
                label = stringResource(Res.string.action_cancel),
                onClick = { actions.onShowPicker(false) },
                modifier = Modifier.weight(1f),
            )
            if (picked.isNotEmpty()) {
                ActionButton(
                    label = pluralStringResource(Res.plurals.series_add_count, picked.size, picked.size),
                    onClick = actions.onAddPicked,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
