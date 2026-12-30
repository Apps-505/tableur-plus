package com.leclaude.tableurplus.feature.counter.editgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.feature.counter.setup.CounterEndSection
import com.leclaude.tableurplus.feature.editgame.EditGameFrame
import com.leclaude.tableurplus.feature.editgame.StartedRound
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.edit_game_limit_min
import com.leclaude.tableurplus.resources.edit_game_rounds_min
import com.leclaude.tableurplus.resources.edit_game_target_min
import com.leclaude.tableurplus.resources.skyjo_round_started
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Unit

@Composable
fun CounterEditGameRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CounterEditGameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CloseWhenDeleted(state.closed, onBack)
    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }
    CounterEditGameScreen(state, onBack, onEnd = viewModel::setEnd, onSave = viewModel::save, modifier = modifier)
}

/** Nouvelle fin d'une partie en cours, valable à partir de la prochaine manche. */
@Composable
fun CounterEditGameScreen(
    state: CounterEditGameUiState,
    onBack: () -> Unit,
    onEnd: (CounterEnd) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val edit = state.edit
    EditGameFrame(
        nextRound = edit?.nextRound,
        started = edit?.takeIf { it.roundStarted }?.let {
            StartedRound(stringResource(Res.string.skyjo_round_started, it.nextRound), erases = false)
        },
        canSave = edit?.canSave == true && !state.saving,
        saveFailed = state.saveFailed,
        onBack = onBack,
        onMoveSeat = { _, _ -> },
        onSave = onSave,
        modifier = modifier,
    ) {
        if (edit == null) return@EditGameFrame
        item(key = "end") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CounterEndSection(edit.end, onEnd)
                edit.minimum?.let { EndError(edit, it) }
            }
        }
    }
}

/** Fin déjà atteinte : ce qu'il faut au minimum. */
@Composable
private fun EndError(edit: CounterEditGameUi, minimum: Int) {
    val text = when {
        edit.end is CounterEnd.RoundCount -> pluralStringResource(Res.plurals.edit_game_rounds_min, minimum, minimum)
        edit.order == ScoreOrder.HIGHEST_WINS -> stringResource(Res.string.edit_game_target_min, minimum)
        else -> stringResource(Res.string.edit_game_limit_min, minimum)
    }
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}
