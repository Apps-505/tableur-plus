package com.leclaude.tableurplus.feature.counter.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.counter_end_manual
import com.leclaude.tableurplus.resources.counter_end_score_label
import com.leclaude.tableurplus.resources.end_duplicate_title
import com.leclaude.tableurplus.resources.end_limit_minimum
import com.leclaude.tableurplus.resources.end_more_rounds
import com.leclaude.tableurplus.resources.end_resume_title
import com.leclaude.tableurplus.resources.end_rounds_played
import com.leclaude.tableurplus.resources.end_rounds_total
import com.leclaude.tableurplus.resources.history_duplicate
import com.leclaude.tableurplus.resources.history_resume
import com.leclaude.tableurplus.resources.option_other
import com.leclaude.tableurplus.resources.target_minimum
import com.leclaude.tableurplus.resources.target_step
import com.leclaude.tableurplus.ui.components.ChoiceLine
import com.leclaude.tableurplus.ui.components.SoleNumberField
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Unit

/** Choix de la nouvelle fin pour reprendre ou dupliquer : une valeur proposée, à la main, ou une valeur tapée. */
@Composable
fun CounterEndDialog(request: CounterEndRequest, onConfirm: (CounterEnd) -> Unit, onDismiss: () -> Unit) {
    // Rang du choix proposé ; null : valeur tapée.
    var selected by rememberSaveable(request) { mutableStateOf<Int?>(0) }
    var typed by rememberSaveable(request) { mutableStateOf("") }
    val end = selected?.let { request.choices[it].end } ?: request.parse(typed)
    val confirm = { end?.let(onConfirm) ?: Unit }
    val resume = request.action == CounterEndAction.RESUME
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (resume) Res.string.end_resume_title else Res.string.end_duplicate_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()).selectableGroup(),
            ) {
                Text(text = hint(request), style = MaterialTheme.typography.bodyMedium)
                request.choices.forEachIndexed { index, choice ->
                    ChoiceLine(choiceLabel(choice), selected = selected == index, enabled = true) { selected = index }
                }
                ChoiceLine(stringResource(Res.string.option_other), selected = selected == null, enabled = true) {
                    selected = null
                }
                if (selected == null) {
                    SoleNumberField(
                        value = typed,
                        onValue = { typed = it },
                        label = valueLabel(request.end),
                        onDone = confirm,
                        error = typed.isNotEmpty() && end == null,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = confirm, enabled = end != null) {
                Text(stringResource(if (resume) Res.string.history_resume else Res.string.history_duplicate))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/** Pourquoi il faut une nouvelle fin, et sa plus petite valeur. */
@Composable
private fun hint(request: CounterEndRequest): String = when {
    request.end is CounterEnd.RoundCount ->
        pluralStringResource(Res.plurals.end_rounds_played, request.played, request.played)

    request.order == ScoreOrder.HIGHEST_WINS -> stringResource(Res.string.target_minimum, request.minimum)

    else -> stringResource(Res.string.end_limit_minimum, request.minimum)
}

@Composable
private fun choiceLabel(choice: CounterEndRequest.Choice): String = when (val end = choice.end) {
    is CounterEnd.Target -> stringResource(Res.string.target_step, end.score, choice.step)

    is CounterEnd.RoundCount ->
        pluralStringResource(Res.plurals.end_more_rounds, choice.step, choice.step, end.rounds)

    CounterEnd.Manual -> stringResource(Res.string.counter_end_manual)
}

@Composable
private fun valueLabel(end: CounterEnd): String = stringResource(
    if (end is CounterEnd.RoundCount) Res.string.end_rounds_total else Res.string.counter_end_score_label,
)
