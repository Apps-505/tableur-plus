package com.leclaude.tableurplus.feature.skyjo.editgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoEditError
import com.leclaude.tableurplus.feature.editgame.EditGameFrame
import com.leclaude.tableurplus.feature.editgame.StartedRound
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.feature.players.NewPlayerDialog
import com.leclaude.tableurplus.feature.setup.ArrivalField
import com.leclaude.tableurplus.feature.setup.AvailablePlayers
import com.leclaude.tableurplus.feature.setup.PlayersIntro
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.feature.setup.SeatCard
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoEndSection
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoSeatingInfo
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoVariantsSection
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.edit_game_limit_min
import com.leclaude.tableurplus.resources.edit_game_rounds_min
import com.leclaude.tableurplus.resources.edit_game_survival_hint
import com.leclaude.tableurplus.resources.game_eliminated
import com.leclaude.tableurplus.resources.skyjo_arrival_error
import com.leclaude.tableurplus.resources.skyjo_edit_players_hint
import com.leclaude.tableurplus.resources.skyjo_erases_draft
import com.leclaude.tableurplus.resources.skyjo_round_started
import com.leclaude.tableurplus.ui.format.score
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.reorderable.ReorderableLazyListState
import kotlin.Unit

@Composable
fun SkyjoEditGameRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SkyjoEditGameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CloseWhenDeleted(state.closed, onBack)
    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }
    SkyjoEditGameScreen(
        state = state,
        actions = SkyjoEditGameActions(
            onBack = onBack,
            onSeat = viewModel::seat,
            onUnseat = viewModel::unseat,
            onMoveSeat = viewModel::moveSeat,
            onShiftSeat = viewModel::shiftSeat,
            onArrival = viewModel::setArrival,
            onSettings = viewModel::setSettings,
            onShowNewPlayerDialog = viewModel::showNewPlayerDialog,
            onAddNewPlayer = viewModel::addNewPlayer,
            onSave = viewModel::save,
        ),
        modifier = modifier,
    )
}

/** Modification d'une partie en cours, valable à partir de la prochaine manche. */
@Composable
fun SkyjoEditGameScreen(state: SkyjoEditGameUiState, actions: SkyjoEditGameActions, modifier: Modifier = Modifier) {
    val edit = state.edit
    EditGameFrame(
        nextRound = edit?.nextRound,
        started = edit?.takeIf { it.roundStarted }?.let { startedRound(it) },
        canSave = edit?.canSave == true && !state.saving,
        saveFailed = state.saveFailed,
        onBack = actions.onBack,
        onMoveSeat = actions.onMoveSeat,
        onSave = actions.onSave,
        modifier = modifier,
    ) { reorderState ->
        if (edit == null) return@EditGameFrame
        item(key = "playersTitle") {
            PlayersIntro(stringResource(Res.string.skyjo_edit_players_hint, score(edit.defaultArrival)))
        }
        seatItems(edit, reorderState, actions)
        item(key = "playersFooter") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SkyjoSeatingInfo(edit.seats.size)
                AvailablePlayers(edit.available, actions.onSeat, onNewPlayer = { actions.onShowNewPlayerDialog(true) })
            }
        }
        item(key = "end") { EndSettings(edit, actions.onSettings) }
        item(key = "variants") {
            SkyjoVariantsSection(edit.settings, onVariants = { actions.onSettings(edit.settings.copy(variants = it)) })
        }
    }
    if (state.newPlayerDialog) {
        NewPlayerDialog(
            error = state.nameError,
            onConfirm = actions.onAddNewPlayer,
            onDismiss = { actions.onShowNewPlayerDialog(false) },
        )
    }
}

/** Manche commencée : la saisie est gardée, sauf si un de ses joueurs s'en va. */
@Composable
private fun startedRound(edit: SkyjoEditGameUi) = StartedRound(
    text = stringResource(
        if (edit.erasesDraft) Res.string.skyjo_erases_draft else Res.string.skyjo_round_started,
        edit.nextRound,
    ),
    erases = edit.erasesDraft,
)

private fun LazyListScope.seatItems(
    edit: SkyjoEditGameUi,
    reorderState: ReorderableLazyListState,
    actions: SkyjoEditGameActions,
) {
    itemsIndexed(edit.seats, key = { _, seat -> seat.player.id.value }) { index, seat ->
        SeatCard(
            seat = SeatedPlayer(seat.player, index, seat.colorIndex),
            reorderState = reorderState,
            dealerDescription = null,
            actions = SeatActions(onUnseat = actions.onUnseat, onShift = actions.onShiftSeat),
            extra = {
                seat.eliminatedAt?.let {
                    Text(
                        text = stringResource(Res.string.game_eliminated, it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 12.dp, bottom = 10.dp),
                    )
                }
                seat.arrival?.let { arrival ->
                    val error = stringResource(Res.string.skyjo_arrival_error).takeIf { !arrival.valid }
                    ArrivalField(seat.player, arrival.text, error, actions.onArrival)
                }
            },
        )
    }
}

@Composable
private fun EndSettings(edit: SkyjoEditGameUi, onSettings: (SkyjoGameSettings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SkyjoEndSection(edit.settings.end, onEnd = { onSettings(edit.settings.copy(end = it)) })
        edit.errors.forEach { error -> EndError(error) }
        if (edit.seats.any { it.eliminatedAt != null }) {
            Text(
                text = stringResource(Res.string.edit_game_survival_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Fin de partie déjà atteinte : ce qu'il faut au minimum. */
@Composable
private fun EndError(error: SkyjoEditError) {
    val text = when (error) {
        is SkyjoEditError.LimitTooLow -> stringResource(Res.string.edit_game_limit_min, error.minimum)

        is SkyjoEditError.TooFewRounds ->
            pluralStringResource(Res.plurals.edit_game_rounds_min, error.minimum, error.minimum)

        SkyjoEditError.PlayerCount, SkyjoEditError.Arrivals -> return
    }
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}
