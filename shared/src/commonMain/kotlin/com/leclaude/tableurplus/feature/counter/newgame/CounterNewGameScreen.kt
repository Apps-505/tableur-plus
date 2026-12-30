package com.leclaude.tableurplus.feature.counter.newgame

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.feature.counter.form.CounterFormActions
import com.leclaude.tableurplus.feature.counter.form.CounterFormSheet
import com.leclaude.tableurplus.feature.counter.form.CounterFormViewModel
import com.leclaude.tableurplus.feature.counter.setup.counterEndLabel
import com.leclaude.tableurplus.feature.newgame.MissingChoice
import com.leclaude.tableurplus.feature.newgame.NewGameFrame
import com.leclaude.tableurplus.feature.newgame.NewGameFrameState
import com.leclaude.tableurplus.feature.newgame.PlayersCard
import com.leclaude.tableurplus.feature.players.NewPlayerDialog
import com.leclaude.tableurplus.feature.series.SeriesPanelActions
import com.leclaude.tableurplus.feature.series.seriesSummary
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.feature.setup.SettingRow
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.counter_edit
import com.leclaude.tableurplus.resources.counter_order_highest
import com.leclaude.tableurplus.resources.counter_order_lowest
import com.leclaude.tableurplus.resources.counter_setting
import com.leclaude.tableurplus.resources.new_game_end
import com.leclaude.tableurplus.resources.new_game_end_edit
import com.leclaude.tableurplus.resources.series_edit
import com.leclaude.tableurplus.resources.series_title
import com.leclaude.tableurplus.resources.skyjo_players_missing
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CounterNewGameRoute(
    onBack: () -> Unit,
    onGame: (PlayableGame) -> Unit,
    onGameCreated: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CounterNewGameViewModel = koinViewModel(),
    formViewModel: CounterFormViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val form by formViewModel.form.collectAsStateWithLifecycle()
    val created by formViewModel.created.collectAsStateWithLifecycle()
    LaunchedEffect(state.createdGameId) { state.createdGameId?.let(onGameCreated) }
    LaunchedEffect(created) {
        created?.let {
            formViewModel.onCreatedShown()
            viewModel.selectCounter(it)
        }
    }
    val actions = CounterNewGameActions(
        onBack = onBack,
        onGame = onGame,
        onCounter = viewModel::selectCounter,
        onNewCounter = formViewModel::create,
        onEditCounter = formViewModel::edit,
        onSource = viewModel::selectSource,
        onOpenPanel = viewModel::openPanel,
        onClosePanel = viewModel::closePanel,
        onSeat = viewModel::seat,
        onMoveSeat = viewModel::moveSeat,
        seats = SeatActions(onUnseat = viewModel::unseat, onShift = viewModel::shiftSeat),
        onEnd = viewModel::setEnd,
        series = SeriesPanelActions(viewModel::toggleSeries, viewModel::createSeries),
        onShowNewPlayerDialog = viewModel::showNewPlayerDialog,
        onAddNewPlayer = viewModel::addNewPlayer,
        onStart = viewModel::start,
    )
    CounterNewGameScreen(state, actions, modifier)
    state.panel?.let { CounterNewGameSheet(state, it, actions) }
    form?.let { CounterFormSheet(it, formActions(formViewModel)) }
    if (state.newPlayerDialog) {
        NewPlayerDialog(
            error = state.nameError,
            onConfirm = actions.onAddNewPlayer,
            onDismiss = { actions.onShowNewPlayerDialog(false) },
        )
    }
}

private fun formActions(viewModel: CounterFormViewModel) = CounterFormActions(
    onName = viewModel::setName,
    onIcon = viewModel::setIcon,
    onOrder = viewModel::setOrder,
    onEnd = viewModel::setEnd,
    onSave = viewModel::save,
    onDelete = viewModel::delete,
    onDismiss = viewModel::close,
)

/** Nouvelle partie d'un compteur : le compteur, puis un résumé des réglages, chacun modifiable dans un volet. */
@Composable
fun CounterNewGameScreen(state: CounterNewGameUiState, actions: CounterNewGameActions, modifier: Modifier = Modifier) {
    NewGameFrame(
        state = NewGameFrameState(
            game = PlayableGame.COUNTER,
            loading = state.loading,
            source = state.source,
            previous = state.previous,
            missing = state.missing,
            canStart = state.canStart,
        ),
        onBack = actions.onBack,
        onGame = actions.onGame,
        onSource = actions.onSource,
        onMissing = { missing ->
            when (missing) {
                MissingChoice.COUNTER -> actions.onNewCounter()
                MissingChoice.PLAYERS, MissingChoice.DEALER -> actions.onOpenPanel(CounterNewGamePanel.PLAYERS)
            }
        },
        onStart = actions.onStart,
        modifier = modifier,
        underGame = { CounterChoice(state.counters, state.counter, actions.onCounter, actions.onNewCounter) },
    ) {
        val counter = state.counter ?: return@NewGameFrame
        val end = state.end ?: return@NewGameFrame
        item(key = "players") {
            PlayersCard(
                seats = state.seats,
                missing = stringResource(Res.string.skyjo_players_missing),
                onEdit = { actions.onOpenPanel(CounterNewGamePanel.PLAYERS) },
                onDealer = null,
            ) { CounterSeatingInfo(state.seats.size) }
        }
        item(key = "settings") { SettingsCard(counter, end, seriesSummary(state.series), actions) }
    }
}

@Composable
private fun SettingsCard(counter: Counter, end: CounterEnd, series: String, actions: CounterNewGameActions) {
    Card(shape = RoundedCornerShape(16.dp)) {
        Column {
            SettingRow(
                title = stringResource(Res.string.counter_setting),
                summary = stringResource(
                    when (counter.order) {
                        ScoreOrder.HIGHEST_WINS -> Res.string.counter_order_highest
                        ScoreOrder.LOWEST_WINS -> Res.string.counter_order_lowest
                    },
                ),
                edit = stringResource(Res.string.counter_edit),
                onEdit = { actions.onEditCounter(counter.id) },
            )
            HorizontalDivider()
            SettingRow(
                title = stringResource(Res.string.new_game_end),
                summary = counterEndLabel(end, counter.order).replaceFirstChar(Char::uppercase),
                edit = stringResource(Res.string.new_game_end_edit),
                onEdit = { actions.onOpenPanel(CounterNewGamePanel.END) },
            )
            HorizontalDivider()
            SettingRow(
                title = stringResource(Res.string.series_title),
                summary = series,
                edit = stringResource(Res.string.series_edit),
                onEdit = { actions.onOpenPanel(CounterNewGamePanel.SERIES) },
            )
        }
    }
}
