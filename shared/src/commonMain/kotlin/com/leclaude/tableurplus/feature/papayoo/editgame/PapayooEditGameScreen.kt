package com.leclaude.tableurplus.feature.papayoo.editgame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.editgame.EditGameFrame
import com.leclaude.tableurplus.feature.editgame.StartedRound
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooTargetSection
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooVariantsSection
import com.leclaude.tableurplus.feature.players.NewPlayerDialog
import com.leclaude.tableurplus.feature.setup.PlayersIntro
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.edit_game_dealer_hint
import com.leclaude.tableurplus.resources.edit_game_erases_draft
import com.leclaude.tableurplus.resources.edit_game_players_hint
import com.leclaude.tableurplus.resources.edit_game_round_started
import com.leclaude.tableurplus.ui.components.DealerHint
import com.leclaude.tableurplus.ui.components.WrongFields
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Unit

@Composable
fun PapayooEditGameRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PapayooEditGameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CloseWhenDeleted(state.closed, onBack)
    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }
    PapayooEditGameScreen(
        state = state,
        actions = PapayooEditGameActions(
            onBack = onBack,
            onSeat = viewModel::seat,
            onUnseat = viewModel::unseat,
            onMoveSeat = viewModel::moveSeat,
            onShiftSeat = viewModel::shiftSeat,
            onArrival = viewModel::setArrival,
            onDealer = viewModel::setDealer,
            onRotation = viewModel::setRotation,
            onTarget = viewModel::setTarget,
            onVariantsEnabled = viewModel::setVariantsEnabled,
            onVariants = viewModel::setVariants,
            onShowNewPlayerDialog = viewModel::showNewPlayerDialog,
            onAddNewPlayer = { name, icon -> viewModel.addNewPlayer(name, icon) },
            onSave = viewModel::save,
        ),
        modifier = modifier,
    )
}

/** Modification d'une partie en cours, valable à partir de la prochaine manche. */
@Composable
fun PapayooEditGameScreen(
    state: PapayooEditGameUiState,
    actions: PapayooEditGameActions,
    modifier: Modifier = Modifier,
) {
    val edit = state.edit
    val wrongPoints = remember { WrongFields() }
    EditGameFrame(
        nextRound = edit?.nextRound,
        started = edit?.takeIf { it.roundStarted }?.let { startedRound(it) },
        canSave = edit?.canSave == true && wrongPoints.isEmpty && !state.saving,
        saveFailed = state.saveFailed,
        onBack = actions.onBack,
        onMoveSeat = actions.onMoveSeat,
        onSave = actions.onSave,
        modifier = modifier,
    ) { reorderState ->
        if (edit == null) return@EditGameFrame
        item(key = "playersTitle") {
            PlayersIntro(stringResource(Res.string.edit_game_players_hint, edit.defaultArrival))
        }
        papayooSeatItems(edit, reorderState, actions)
        if (edit.seats.isNotEmpty()) {
            item(key = "dealerHint") { DealerHint(stringResource(Res.string.edit_game_dealer_hint)) }
        }
        item(key = "playersFooter") { PapayooPlayersFooter(edit, actions) }
        item(key = "dealing") { PapayooDealingCard(edit, actions) }
        item(key = "target") { PapayooTargetSection(edit.target, actions.onTarget, minimum = edit.minimumTarget) }
        item(key = "variants") {
            PapayooVariantsSection(
                choice = edit.variantChoice,
                playerCount = edit.seats.size,
                wrongPoints = wrongPoints,
                onEnabled = actions.onVariantsEnabled,
                onVariants = actions.onVariants,
            )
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

/** Manche commencée : ne changer que les variantes ou la cible garde son début ; sinon il sera effacé. */
@Composable
private fun startedRound(edit: PapayooEditGameUi) = StartedRound(
    text = stringResource(
        if (edit.erasesDraft) Res.string.edit_game_erases_draft else Res.string.edit_game_round_started,
        edit.nextRound,
    ),
    erases = edit.erasesDraft,
)
