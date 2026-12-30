package com.leclaude.tableurplus.feature.skullking.newgame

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
import com.leclaude.tableurplus.feature.newgame.MissingChoice
import com.leclaude.tableurplus.feature.newgame.NewGameFrame
import com.leclaude.tableurplus.feature.newgame.NewGameFrameState
import com.leclaude.tableurplus.feature.newgame.PlayersCard
import com.leclaude.tableurplus.feature.players.NewPlayerDialog
import com.leclaude.tableurplus.feature.series.SeriesPanelActions
import com.leclaude.tableurplus.feature.series.seriesSummary
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.feature.setup.SettingRow
import com.leclaude.tableurplus.feature.skullking.setup.SkullKingSeatingInfo
import com.leclaude.tableurplus.feature.skullking.setup.skullKingVariantsLabel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_dealer_edit
import com.leclaude.tableurplus.resources.new_game_dealer_title
import com.leclaude.tableurplus.resources.new_game_variants
import com.leclaude.tableurplus.resources.new_game_variants_edit
import com.leclaude.tableurplus.resources.new_game_variants_none
import com.leclaude.tableurplus.resources.series_edit
import com.leclaude.tableurplus.resources.series_title
import com.leclaude.tableurplus.resources.skull_king_dealing_first
import com.leclaude.tableurplus.resources.skull_king_dealing_missing
import com.leclaude.tableurplus.resources.skull_king_deals
import com.leclaude.tableurplus.resources.skyjo_players_missing
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SkullKingNewGameRoute(
    onBack: () -> Unit,
    onGame: (PlayableGame) -> Unit,
    onGameCreated: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SkullKingNewGameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.createdGameId) { state.createdGameId?.let(onGameCreated) }
    val actions = SkullKingNewGameActions(
        onBack = onBack,
        onGame = onGame,
        onSource = viewModel::selectSource,
        onOpenPanel = viewModel::openPanel,
        onClosePanel = viewModel::closePanel,
        onSeat = viewModel::seat,
        onMoveSeat = viewModel::moveSeat,
        seats = SeatActions(viewModel::setFirstDealer, viewModel::unseat, viewModel::shiftSeat),
        onVariants = viewModel::setVariants,
        series = SeriesPanelActions(viewModel::toggleSeries, viewModel::createSeries),
        onShowNewPlayerDialog = viewModel::showNewPlayerDialog,
        onAddNewPlayer = viewModel::addNewPlayer,
        onStart = viewModel::start,
    )
    SkullKingNewGameScreen(state, actions, modifier)
    state.panel?.let { SkullKingNewGameSheet(state, it, actions) }
    if (state.newPlayerDialog) {
        NewPlayerDialog(
            error = state.nameError,
            onConfirm = actions.onAddNewPlayer,
            onDismiss = { actions.onShowNewPlayerDialog(false) },
        )
    }
}

/** Nouvelle partie de Skull King : un résumé des réglages, chacun modifiable dans un volet. */
@Composable
fun SkullKingNewGameScreen(
    state: SkullKingNewGameUiState,
    actions: SkullKingNewGameActions,
    modifier: Modifier = Modifier,
) {
    NewGameFrame(
        state = NewGameFrameState(
            game = PlayableGame.SKULL_KING,
            loading = state.loading,
            source = state.source,
            previous = state.previous,
            missing = state.missing,
            canStart = state.canStart,
        ),
        onBack = actions.onBack,
        onGame = actions.onGame,
        onSource = actions.onSource,
        onMissing = {
            actions.onOpenPanel(
                when (it) {
                    MissingChoice.COUNTER, MissingChoice.PLAYERS -> SkullKingNewGamePanel.PLAYERS
                    MissingChoice.DEALER -> SkullKingNewGamePanel.DEALING
                },
            )
        },
        onStart = actions.onStart,
        modifier = modifier,
    ) {
        item(key = "players") {
            PlayersCard(
                seats = state.seats,
                missing = stringResource(Res.string.skyjo_players_missing),
                onEdit = { actions.onOpenPanel(SkullKingNewGamePanel.PLAYERS) },
                onDealer = actions.seats.onDealer,
            ) { SkullKingSeatingInfo(state.seats.size) }
        }
        item(key = "settings") { SettingsCard(state, actions.onOpenPanel) }
    }
}

@Composable
private fun SettingsCard(state: SkullKingNewGameUiState, onOpenPanel: (SkullKingNewGamePanel) -> Unit) {
    Card(shape = RoundedCornerShape(16.dp)) {
        SettingRow(
            title = stringResource(Res.string.new_game_dealer_title),
            summary = dealingSummary(state.dealer?.name, state.starter?.name),
            edit = stringResource(Res.string.new_game_dealer_edit),
            onEdit = { onOpenPanel(SkullKingNewGamePanel.DEALING) },
            missing = state.missing == MissingChoice.DEALER,
        )
        HorizontalDivider()
        SettingRow(
            title = stringResource(Res.string.new_game_variants),
            summary = skullKingVariantsLabel(state.form.activeVariants)
                ?: stringResource(Res.string.new_game_variants_none),
            edit = stringResource(Res.string.new_game_variants_edit),
            onEdit = { onOpenPanel(SkullKingNewGamePanel.VARIANTS) },
        )
        HorizontalDivider()
        SettingRow(
            title = stringResource(Res.string.series_title),
            summary = seriesSummary(state.series),
            edit = stringResource(Res.string.series_edit),
            onEdit = { onOpenPanel(SkullKingNewGamePanel.SERIES) },
        )
    }
}

/** « Paul distribue, Julie commence » ; tant qu'il manque des joueurs, seulement le donneur. */
@Composable
private fun dealingSummary(dealer: String?, starter: String?): String = when {
    dealer == null -> stringResource(Res.string.skull_king_dealing_missing)
    starter == null -> stringResource(Res.string.skull_king_deals, dealer)
    else -> stringResource(Res.string.skull_king_dealing_first, dealer, starter)
}
