package com.leclaude.tableurplus.feature.papayoo.newgame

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
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariant
import com.leclaude.tableurplus.feature.newgame.MissingChoice
import com.leclaude.tableurplus.feature.newgame.NewGameFrame
import com.leclaude.tableurplus.feature.newgame.NewGameFrameState
import com.leclaude.tableurplus.feature.newgame.PlayersCard
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooSeatingInfo
import com.leclaude.tableurplus.feature.papayoo.setup.papayooVariantLabel
import com.leclaude.tableurplus.feature.players.NewPlayerDialog
import com.leclaude.tableurplus.feature.series.SeriesPanelActions
import com.leclaude.tableurplus.feature.series.seriesSummary
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.feature.setup.SettingRow
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_dealer_edit
import com.leclaude.tableurplus.resources.new_game_dealer_title
import com.leclaude.tableurplus.resources.new_game_dealing_first
import com.leclaude.tableurplus.resources.new_game_dealing_missing
import com.leclaude.tableurplus.resources.new_game_players_missing
import com.leclaude.tableurplus.resources.new_game_target
import com.leclaude.tableurplus.resources.new_game_target_edit
import com.leclaude.tableurplus.resources.new_game_target_value
import com.leclaude.tableurplus.resources.new_game_variants
import com.leclaude.tableurplus.resources.new_game_variants_edit
import com.leclaude.tableurplus.resources.new_game_variants_none
import com.leclaude.tableurplus.resources.rotation_clockwise_short
import com.leclaude.tableurplus.resources.rotation_counterclockwise_short
import com.leclaude.tableurplus.resources.series_edit
import com.leclaude.tableurplus.resources.series_title
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PapayooNewGameRoute(
    onBack: () -> Unit,
    onGame: (PlayableGame) -> Unit,
    onGameCreated: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PapayooNewGameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.createdGameId) { state.createdGameId?.let(onGameCreated) }
    val actions = PapayooNewGameActions(
        onBack = onBack,
        onGame = onGame,
        onSource = viewModel::selectSource,
        onOpenPanel = viewModel::openPanel,
        onClosePanel = viewModel::closePanel,
        onSeat = viewModel::seat,
        onMoveSeat = viewModel::moveSeat,
        seats = SeatActions(viewModel::setFirstDealer, viewModel::unseat, viewModel::shiftSeat),
        onRotation = viewModel::setRotation,
        onTarget = viewModel::setTarget,
        onVariantsEnabled = viewModel::setVariantsEnabled,
        onVariants = viewModel::setVariants,
        series = SeriesPanelActions(viewModel::toggleSeries, viewModel::createSeries),
        onShowNewPlayerDialog = viewModel::showNewPlayerDialog,
        onAddNewPlayer = viewModel::addNewPlayer,
        onStart = viewModel::start,
    )
    PapayooNewGameScreen(state, actions, modifier)
    state.panel?.let { PapayooNewGameSheet(state, it, actions) }
    if (state.newPlayerDialog) {
        NewPlayerDialog(
            error = state.nameError,
            onConfirm = actions.onAddNewPlayer,
            onDismiss = { actions.onShowNewPlayerDialog(false) },
        )
    }
}

/** Nouvelle partie de Papayoo : un résumé des réglages, chacun modifiable dans un volet. */
@Composable
fun PapayooNewGameScreen(state: PapayooNewGameUiState, actions: PapayooNewGameActions, modifier: Modifier = Modifier) {
    NewGameFrame(
        state = NewGameFrameState(
            game = PlayableGame.PAPAYOO,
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
                    MissingChoice.COUNTER, MissingChoice.PLAYERS -> PapayooNewGamePanel.PLAYERS
                    MissingChoice.DEALER -> PapayooNewGamePanel.DEALING
                },
            )
        },
        onStart = actions.onStart,
        modifier = modifier,
    ) {
        item(key = "players") {
            PlayersCard(
                seats = state.seats,
                missing = stringResource(Res.string.new_game_players_missing),
                onEdit = { actions.onOpenPanel(PapayooNewGamePanel.PLAYERS) },
                onDealer = actions.seats.onDealer,
            ) { PapayooSeatingInfo(state.seats.size) }
        }
        item(key = "settings") { SettingsCard(state, actions.onOpenPanel) }
    }
}

@Composable
private fun SettingsCard(state: PapayooNewGameUiState, onOpenPanel: (PapayooNewGamePanel) -> Unit) {
    Card(shape = RoundedCornerShape(16.dp)) {
        SettingRow(
            title = stringResource(Res.string.new_game_dealer_title),
            summary = dealingSummary(state.dealer?.name, state.form.rotation),
            edit = stringResource(Res.string.new_game_dealer_edit),
            onEdit = { onOpenPanel(PapayooNewGamePanel.DEALING) },
            missing = state.missing == MissingChoice.DEALER,
        )
        HorizontalDivider()
        SettingRow(
            title = stringResource(Res.string.new_game_target),
            summary = state.form.target.let { pluralStringResource(Res.plurals.new_game_target_value, it, it) },
            edit = stringResource(Res.string.new_game_target_edit),
            onEdit = { onOpenPanel(PapayooNewGamePanel.TARGET) },
        )
        HorizontalDivider()
        val variants = PapayooVariant.active(state.form.variants.effective)
        SettingRow(
            title = stringResource(Res.string.new_game_variants),
            summary = if (variants.isEmpty()) {
                stringResource(Res.string.new_game_variants_none)
            } else {
                variants.map { papayooVariantLabel(it) }.joinToString(", ")
            },
            edit = stringResource(Res.string.new_game_variants_edit),
            onEdit = { onOpenPanel(PapayooNewGamePanel.VARIANTS) },
        )
        HorizontalDivider()
        SettingRow(
            title = stringResource(Res.string.series_title),
            summary = seriesSummary(state.series),
            edit = stringResource(Res.string.series_edit),
            onEdit = { onOpenPanel(PapayooNewGamePanel.SERIES) },
        )
    }
}

@Composable
private fun dealingSummary(dealer: String?, rotation: PapayooDealerRotation): String {
    val direction = stringResource(
        when (rotation) {
            PapayooDealerRotation.CLOCKWISE -> Res.string.rotation_clockwise_short
            PapayooDealerRotation.COUNTERCLOCKWISE -> Res.string.rotation_counterclockwise_short
        },
    )
    return if (dealer == null) {
        stringResource(Res.string.new_game_dealing_missing, direction)
    } else {
        stringResource(Res.string.new_game_dealing_first, dealer, direction)
    }
}
