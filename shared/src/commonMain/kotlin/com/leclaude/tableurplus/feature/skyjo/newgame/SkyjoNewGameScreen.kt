package com.leclaude.tableurplus.feature.skyjo.newgame

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.newgame.NewGameFrame
import com.leclaude.tableurplus.feature.newgame.NewGameFrameState
import com.leclaude.tableurplus.feature.newgame.PlayersCard
import com.leclaude.tableurplus.feature.players.NewPlayerDialog
import com.leclaude.tableurplus.feature.series.SeriesPanelActions
import com.leclaude.tableurplus.feature.series.seriesSummary
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.feature.setup.SettingRow
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoModeSection
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoSeatingInfo
import com.leclaude.tableurplus.feature.skyjo.setup.skyjoEndSummary
import com.leclaude.tableurplus.feature.skyjo.setup.skyjoVariantsLabel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_end
import com.leclaude.tableurplus.resources.new_game_end_edit
import com.leclaude.tableurplus.resources.new_game_variants
import com.leclaude.tableurplus.resources.new_game_variants_edit
import com.leclaude.tableurplus.resources.new_game_variants_none
import com.leclaude.tableurplus.resources.series_edit
import com.leclaude.tableurplus.resources.series_title
import com.leclaude.tableurplus.resources.skyjo_players_missing
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SkyjoNewGameRoute(
    onBack: () -> Unit,
    onGame: (PlayableGame) -> Unit,
    onGameCreated: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SkyjoNewGameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.createdGameId) { state.createdGameId?.let(onGameCreated) }
    val actions = SkyjoNewGameActions(
        onBack = onBack,
        onGame = onGame,
        onSource = viewModel::selectSource,
        onOpenPanel = viewModel::openPanel,
        onClosePanel = viewModel::closePanel,
        onSeat = viewModel::seat,
        onMoveSeat = viewModel::moveSeat,
        seats = SeatActions(onUnseat = viewModel::unseat, onShift = viewModel::shiftSeat),
        onSettings = viewModel::setSettings,
        series = SeriesPanelActions(viewModel::toggleSeries, viewModel::createSeries),
        onShowNewPlayerDialog = viewModel::showNewPlayerDialog,
        onAddNewPlayer = viewModel::addNewPlayer,
        onStart = viewModel::start,
    )
    SkyjoNewGameScreen(state, actions, modifier)
    state.panel?.let { SkyjoNewGameSheet(state, it, actions) }
    if (state.newPlayerDialog) {
        NewPlayerDialog(
            error = state.nameError,
            onConfirm = actions.onAddNewPlayer,
            onDismiss = { actions.onShowNewPlayerDialog(false) },
        )
    }
}

/** Nouvelle partie de Skyjo : un résumé des réglages, chacun modifiable dans un volet. */
@Composable
fun SkyjoNewGameScreen(state: SkyjoNewGameUiState, actions: SkyjoNewGameActions, modifier: Modifier = Modifier) {
    NewGameFrame(
        state = NewGameFrameState(
            game = PlayableGame.SKYJO,
            loading = state.loading,
            source = state.source,
            previous = state.previous,
            missing = state.missing,
            canStart = state.canStart,
        ),
        onBack = actions.onBack,
        onGame = actions.onGame,
        onSource = actions.onSource,
        onMissing = { actions.onOpenPanel(SkyjoNewGamePanel.PLAYERS) },
        onStart = actions.onStart,
        modifier = modifier,
    ) {
        item(key = "players") {
            PlayersCard(
                seats = state.seats,
                missing = stringResource(Res.string.skyjo_players_missing),
                onEdit = { actions.onOpenPanel(SkyjoNewGamePanel.PLAYERS) },
                onDealer = null,
            ) { SkyjoSeatingInfo(state.seats.size) }
        }
        item(key = "settings") { SettingsCard(state, actions) }
    }
}

@Composable
private fun SettingsCard(state: SkyjoNewGameUiState, actions: SkyjoNewGameActions) {
    val settings = state.form.settings
    Card(shape = RoundedCornerShape(16.dp)) {
        SkyjoModeSection(settings, actions.onSettings, Modifier.padding(16.dp))
        HorizontalDivider()
        SettingRow(
            title = stringResource(Res.string.new_game_end),
            summary = skyjoEndSummary(settings.end),
            edit = stringResource(Res.string.new_game_end_edit),
            onEdit = { actions.onOpenPanel(SkyjoNewGamePanel.END) },
        )
        HorizontalDivider()
        SettingRow(
            title = stringResource(Res.string.new_game_variants),
            summary = skyjoVariantsLabel(settings) ?: stringResource(Res.string.new_game_variants_none),
            edit = stringResource(Res.string.new_game_variants_edit),
            onEdit = { actions.onOpenPanel(SkyjoNewGamePanel.VARIANTS) },
        )
        HorizontalDivider()
        SettingRow(
            title = stringResource(Res.string.series_title),
            summary = seriesSummary(state.series),
            edit = stringResource(Res.string.series_edit),
            onEdit = { actions.onOpenPanel(SkyjoNewGamePanel.SERIES) },
        )
    }
}
