package com.leclaude.tableurplus.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import com.leclaude.tableurplus.feature.counter.game.CounterEndDialog
import com.leclaude.tableurplus.feature.newgame.PanelFrame
import com.leclaude.tableurplus.feature.newgame.ScrollingPanel
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetDialog
import com.leclaude.tableurplus.feature.series.SeriesPanel
import com.leclaude.tableurplus.feature.series.SeriesPanelActions
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoEndDialog
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.history_empty
import com.leclaude.tableurplus.resources.history_empty_title
import com.leclaude.tableurplus.resources.history_no_match
import com.leclaude.tableurplus.resources.icon_crown
import com.leclaude.tableurplus.resources.nav_history
import com.leclaude.tableurplus.ui.components.EmptyPage
import com.leclaude.tableurplus.ui.components.FormSheet
import com.leclaude.tableurplus.ui.format.monthName
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HistoryRoute(
    onOpenGame: (PlayableGame, Long) -> Unit,
    onOpenSeries: (Long) -> Unit,
    onReplay: (PlayableGame, Long) -> Unit,
    onNewGame: () -> Unit,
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
            onReplay = onReplay,
            onNewGame = onNewGame,
            onDuplicate = viewModel::duplicate,
            onOpenSeries = onOpenSeries,
            onEditSeries = viewModel::editSeries,
            series = SeriesPanelActions(viewModel::toggleSeries, viewModel::createSeries),
            onCloseSeries = viewModel::closeSeries,
            onConfirmTarget = viewModel::confirmTarget,
            onConfirmEnd = viewModel::confirmEnd,
            onConfirmCounterEnd = viewModel::confirmCounterEnd,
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
    initiallyOpen: String? = null,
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
            item(key = "empty") {
                EmptyPage(
                    picture = Res.drawable.icon_crown,
                    title = stringResource(Res.string.history_empty_title),
                    text = stringResource(Res.string.history_empty),
                    onNewGame = actions.onNewGame,
                    modifier = Modifier.padding(top = 60.dp),
                )
            }
            return@LazyColumn
        }
        item(key = "filters") { HistoryFilters(state.filter, actions) }
        if (state.months.isEmpty()) item(key = "noMatch") { Hint(stringResource(Res.string.history_no_match)) }
        state.months.forEach { month ->
            item(key = "month-${month.year}-${month.month}") { MonthTitle(month) }
            items(month.entries, key = ::entryKey) { entry ->
                Entry(entry, state.now, open, onToggle = { key -> open = key.takeIf { open != key } }, actions)
            }
        }
    }
    state.targetRequest?.let { PapayooTargetDialog(it, actions.onConfirmTarget, onDismiss = actions.onDismissCopy) }
    state.seriesPicker?.let { picker ->
        FormSheet(onDismiss = actions.onCloseSeries) {
            PanelFrame(onClose = actions.onCloseSeries) { frame ->
                ScrollingPanel(frame) { SeriesPanel(picker.game, picker.options, actions.series) }
            }
        }
    }
    state.endRequest?.let { SkyjoEndDialog(it, onConfirm = actions.onConfirmEnd, onDismiss = actions.onDismissCopy) }
    state.counterEndRequest?.let {
        CounterEndDialog(it, onConfirm = actions.onConfirmCounterEnd, onDismiss = actions.onDismissCopy)
    }
}

/** Désigne une partie de la liste : la même peut être dans plusieurs séries, une seule est dépliée. */
fun historyKey(gameId: Long, seriesId: Long? = null): String = "${seriesId ?: "-"}/$gameId"

private fun entryKey(entry: HistoryEntryUi): String = when (entry) {
    is HistoryEntryUi.OfGame -> historyKey(entry.game.item.gameId)
    is HistoryEntryUi.OfSeries -> "series-${entry.id}"
}

@Composable
private fun Entry(
    entry: HistoryEntryUi,
    now: Long,
    open: String?,
    onToggle: (String) -> Unit,
    actions: HistoryActions,
) = when (entry) {
    is HistoryEntryUi.OfGame -> {
        val key = historyKey(entry.game.item.gameId)
        HistoryCard(entry.game, now, open == key, onToggle = { onToggle(key) }, actions)
    }

    is HistoryEntryUi.OfSeries -> HistorySeriesCard(
        series = entry,
        now = now,
        openGame = entry.games.map { it.item.gameId }.firstOrNull { open == historyKey(it, entry.id) },
        onToggle = { onToggle(historyKey(it, entry.id)) },
        actions = actions,
    )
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
