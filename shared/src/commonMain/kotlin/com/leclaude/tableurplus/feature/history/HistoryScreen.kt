package com.leclaude.tableurplus.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetDialog
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoEndDialog
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.history_empty
import com.leclaude.tableurplus.resources.history_no_match
import com.leclaude.tableurplus.resources.nav_history
import com.leclaude.tableurplus.ui.format.monthName
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Long
import kotlin.Unit

@Composable
fun HistoryRoute(
    onOpenGame: (PlayableGame, Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val openCopy by viewModel.openCopy.collectAsStateWithLifecycle()
    LaunchedEffect(openCopy) {
        openCopy?.let { (game, gameId) ->
            viewModel.onNavigated()
            onOpenGame(game, gameId)
        }
    }
    HistoryScreen(
        state = state,
        actions = HistoryActions(
            onQuery = viewModel::setQuery,
            onGame = viewModel::toggleGame,
            onStatus = viewModel::setStatus,
            onOpen = onOpenGame,
            onDuplicate = viewModel::duplicate,
            onConfirmTarget = viewModel::confirmTarget,
            onConfirmEnd = viewModel::confirmEnd,
            onDismissCopy = viewModel::dismissCopy,
        ),
        modifier = modifier,
    )
}

/** Historique de tous les jeux : recherche, filtres, puis les parties par mois. [initiallyOpen] : partie dépliée. */
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    actions: HistoryActions,
    modifier: Modifier = Modifier,
    initiallyOpen: Long? = null,
) {
    var open by rememberSaveable { mutableStateOf(initiallyOpen) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(
                text = stringResource(Res.string.nav_history),
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (state.loading) return@LazyColumn
        if (!state.hasGames) {
            item(key = "empty") { Hint(stringResource(Res.string.history_empty)) }
            return@LazyColumn
        }
        item(key = "filters") { HistoryFilters(state.filter, actions) }
        if (state.months.isEmpty()) item(key = "noMatch") { Hint(stringResource(Res.string.history_no_match)) }
        state.months.forEach { month ->
            item(key = "month-${month.year}-${month.month}") { MonthTitle(month) }
            items(month.games, key = { it.item.gameId }) { game ->
                val id = game.item.gameId
                HistoryCard(
                    game = game,
                    now = state.now,
                    open = open == id,
                    onToggle = { open = id.takeIf { open != id } },
                    actions = actions,
                )
            }
        }
    }
    state.targetRequest?.let { PapayooTargetDialog(it, actions.onConfirmTarget, onDismiss = actions.onDismissCopy) }
    state.endRequest?.let { SkyjoEndDialog(it, onConfirm = actions.onConfirmEnd, onDismiss = actions.onDismissCopy) }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun MonthTitle(month: HistoryMonthUi) {
    val name = monthName(month.month).replaceFirstChar(Char::uppercase)
    Text(
        text = if (month.showYear) "$name ${month.year}" else name,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
}
