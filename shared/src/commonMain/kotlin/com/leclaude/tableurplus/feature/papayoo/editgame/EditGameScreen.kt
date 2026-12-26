package com.leclaude.tableurplus.feature.papayoo.editgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.papayoo.setup.VariantsSection
import com.leclaude.tableurplus.feature.players.NewPlayerDialog
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.edit_game
import com.leclaude.tableurplus.resources.edit_game_dealer_hint
import com.leclaude.tableurplus.resources.edit_game_erase_title
import com.leclaude.tableurplus.resources.edit_game_erases_draft
import com.leclaude.tableurplus.resources.edit_game_from_round
import com.leclaude.tableurplus.resources.edit_game_round_started
import com.leclaude.tableurplus.resources.edit_game_save
import com.leclaude.tableurplus.ui.components.DealerHint
import com.leclaude.tableurplus.ui.components.HeaderInfo
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.ScreenHeader
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun EditGameRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: EditGameViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }
    EditGameScreen(
        state = state,
        actions = EditGameActions(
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
fun EditGameScreen(state: EditGameUiState, actions: EditGameActions, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromId = from.key as? Long
        val toId = to.key as? Long
        if (fromId != null && toId != null) actions.onMoveSeat(PlayerId(fromId), PlayerId(toId))
    }
    var confirmErase by rememberSaveable { mutableStateOf(false) }
    val edit = state.edit
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") { Header(edit?.nextRound, onBack = actions.onBack) }
            if (edit == null) return@LazyColumn
            if (edit.roundStarted) item(key = "started") { StartedBanner(edit) }
            item(key = "playersTitle") { PlayersIntro(edit.defaultArrival) }
            seatItems(edit, reorderState, actions)
            if (edit.seats.isNotEmpty()) {
                item(key = "dealerHint") { DealerHint(stringResource(Res.string.edit_game_dealer_hint)) }
            }
            item(key = "playersFooter") { PlayersFooter(edit, actions) }
            item(key = "dealing") { DealingCard(edit, actions) }
            item(key = "target") { TargetCard(edit, actions.onTarget) }
            item(key = "variants") {
                VariantsSection(edit.variantChoice, edit.seats.size, actions.onVariantsEnabled, actions.onVariants)
            }
            item(key = "save") {
                MainButton(
                    label = stringResource(Res.string.edit_game_save),
                    onClick = { if (edit.erasesDraft) confirmErase = true else actions.onSave() },
                    enabled = edit.canSave && !state.saving,
                )
            }
        }
    }
    if (confirmErase && edit != null) {
        EraseDialog(
            nextRound = edit.nextRound,
            onConfirm = {
                confirmErase = false
                actions.onSave()
            },
            onDismiss = { confirmErase = false },
        )
    }
    if (state.newPlayerDialog) {
        NewPlayerDialog(
            error = state.nameError,
            onConfirm = actions.onAddNewPlayer,
            onDismiss = { actions.onShowNewPlayerDialog(false) },
        )
    }
}

@Composable
private fun Header(nextRound: Int?, onBack: () -> Unit) {
    ScreenHeader(
        title = stringResource(Res.string.edit_game),
        onBack = onBack,
        subtitle = { nextRound?.let { HeaderInfo(stringResource(Res.string.edit_game_from_round, it)) } },
    )
}

/** Manche commencée : ne changer que les variantes garde son début ; sinon il sera effacé. */
@Composable
private fun StartedBanner(edit: EditGameUi) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (edit.erasesDraft) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
    ) {
        Text(
            text = stringResource(
                if (edit.erasesDraft) Res.string.edit_game_erases_draft else Res.string.edit_game_round_started,
                edit.nextRound,
            ),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp),
        )
    }
}

/** Confirmation avant d'effacer le début de la manche commencée. */
@Composable
private fun EraseDialog(nextRound: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.edit_game_erase_title)) },
        text = { Text(stringResource(Res.string.edit_game_erases_draft, nextRound)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.edit_game_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
