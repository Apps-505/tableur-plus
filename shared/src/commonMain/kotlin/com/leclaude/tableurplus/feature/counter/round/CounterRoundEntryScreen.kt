package com.leclaude.tableurplus.feature.counter.round

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.feature.game.DeleteRoundButton
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.counter_round_points
import com.leclaude.tableurplus.resources.counter_total
import com.leclaude.tableurplus.resources.entry_edit_title
import com.leclaude.tableurplus.resources.entry_missing_score
import com.leclaude.tableurplus.resources.entry_step_down
import com.leclaude.tableurplus.resources.entry_step_up
import com.leclaude.tableurplus.resources.entry_title
import com.leclaude.tableurplus.resources.entry_validate
import com.leclaude.tableurplus.ui.components.EntryIssue
import com.leclaude.tableurplus.ui.components.NumberStepper
import com.leclaude.tableurplus.ui.components.NumberStepperLabels
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.components.SaveButton
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.components.rememberNumberFieldChain
import com.leclaude.tableurplus.ui.format.enumeration
import com.leclaude.tableurplus.ui.format.score
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CounterRoundEntryRoute(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CounterRoundEntryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CloseWhenDeleted(state.closed, onBack)
    LaunchedEffect(state.entry?.saved) {
        if (state.entry?.saved == true) onSaved()
    }
    CounterRoundEntryScreen(
        state = state,
        actions = CounterRoundEntryActions(
            onBack = onBack,
            onScore = viewModel::setScore,
            onSave = viewModel::save,
            onDeleteRound = viewModel::deleteRound,
        ),
        modifier = modifier,
    )
}

/** Saisie d'une manche : les points de chacun, son nouveau total et la validation. */
@Composable
fun CounterRoundEntryScreen(
    state: CounterRoundEntryUiState,
    actions: CounterRoundEntryActions,
    modifier: Modifier = Modifier,
) {
    val entry = state.entry
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        if (entry == null) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                val title = if (entry.correcting) Res.string.entry_edit_title else Res.string.entry_title
                ScreenHeader(stringResource(title, entry.roundNumber), onBack = actions.onBack)
            }
            item(key = "scores") { ScoresCard(entry, actions) }
            item(key = "save") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (entry.missing.isNotEmpty()) {
                        EntryIssue(
                            text = stringResource(Res.string.entry_missing_score, enumeration(entry.missing)),
                            wrong = false,
                        )
                    }
                    SaveButton(
                        label = stringResource(Res.string.entry_validate),
                        onClick = actions.onSave,
                        enabled = entry.canSave,
                        failed = entry.saveFailed,
                    )
                    if (entry.correcting) DeleteRoundButton(entry.roundNumber, actions.onDeleteRound)
                }
            }
        }
    }
}

@Composable
private fun ScoresCard(entry: CounterRoundEntryUi, actions: CounterRoundEntryActions) {
    val chain = rememberNumberFieldChain(entry.seats.map { it.id })
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(stringResource(Res.string.counter_round_points), style = MaterialTheme.typography.titleSmall)
            entry.seats.forEach { seat ->
                Row(
                    modifier = Modifier.heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlayerAvatar(seat.name, seat.colorIndex)
                    Column(modifier = Modifier.weight(1f)) {
                        PlayerName(seat.name, MaterialTheme.typography.titleSmall)
                        Total(seat)
                    }
                    NumberStepper(
                        chain = chain,
                        fieldKey = seat.id,
                        labels = NumberStepperLabels(
                            field = seat.name,
                            down = stringResource(Res.string.entry_step_down, seat.name),
                            up = stringResource(Res.string.entry_step_up, seat.name),
                        ),
                        rules = CounterRoundEntryLogic,
                        value = seat.text,
                        onValue = { actions.onScore(seat.id, it) },
                    )
                }
            }
        }
    }
}

/** « 604 → 686 » ; « → −20499 » si les deux totaux ne tiennent pas sur la ligne ; « Total : 604 » sans score. */
@Composable
private fun Total(seat: CounterSeatUi) {
    val style = MaterialTheme.typography.bodySmall
    val before = score(seat.totalBefore)
    val after = seat.score?.let { "→ " + score(seat.totalBefore + it) }
    val full = if (after == null) stringResource(Res.string.counter_total, before) else "$before $after"
    val measurer = rememberTextMeasurer()
    BoxWithConstraints {
        val fits = measurer.measure(full, style, softWrap = false).size.width <= constraints.maxWidth
        Text(
            text = if (fits || after == null) full else after,
            style = style,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
