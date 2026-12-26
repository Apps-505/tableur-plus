package com.leclaude.tableurplus.feature.skyjo.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoEndChoices
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.end_duplicate_title
import com.leclaude.tableurplus.resources.end_limit_minimum
import com.leclaude.tableurplus.resources.end_more_rounds
import com.leclaude.tableurplus.resources.end_resume_title
import com.leclaude.tableurplus.resources.end_rounds_played
import com.leclaude.tableurplus.resources.end_rounds_total
import com.leclaude.tableurplus.resources.history_duplicate
import com.leclaude.tableurplus.resources.history_resume
import com.leclaude.tableurplus.resources.new_game_limit_points
import com.leclaude.tableurplus.resources.option_other
import com.leclaude.tableurplus.resources.target_step
import com.leclaude.tableurplus.ui.components.ChoiceLine
import com.leclaude.tableurplus.ui.components.digitsOnly
import com.leclaude.tableurplus.ui.components.numberKeyboard
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.String
import kotlin.Unit

/** Choix de la nouvelle fin de partie pour reprendre ou dupliquer : limite, nombre de manches, ou les deux. */
@Composable
fun SkyjoEndDialog(request: SkyjoEndRequest, onConfirm: (SkyjoGameEnd) -> Unit, onDismiss: () -> Unit) {
    val limit = rememberStepState(request, request.limits, SkyjoEndChoices::parseLimit)
    val rounds = rememberStepState(request, request.rounds, SkyjoEndChoices::parseRounds)
    val end = request.newEnd(limit?.value, rounds?.value)
    val resume = request.action == SkyjoEndAction.RESUME
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (resume) Res.string.end_resume_title else Res.string.end_duplicate_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                limit?.let {
                    val hint = stringResource(Res.string.end_limit_minimum, it.choices.minimum)
                    StepSection(it, hint, label = stringResource(Res.string.new_game_limit_points)) { choice ->
                        stringResource(Res.string.target_step, choice.value, choice.step)
                    }
                }
                rounds?.let {
                    val played = it.choices.current
                    val hint = pluralStringResource(Res.plurals.end_rounds_played, played, played)
                    StepSection(it, hint, label = stringResource(Res.string.end_rounds_total)) { choice ->
                        pluralStringResource(Res.plurals.end_more_rounds, choice.step, choice.step, choice.value)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { end?.let(onConfirm) }, enabled = end != null) {
                Text(stringResource(if (resume) Res.string.history_resume else Res.string.history_duplicate))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/** Choix en cours : une valeur proposée, ou une valeur tapée ([selected] null). */
@Stable
private class StepState(
    val choices: SkyjoStepChoices,
    selected: MutableState<Int?>,
    typed: MutableState<String>,
    private val parse: (String) -> Int?,
) {
    var selected by selected
    var typed by typed

    val value: Int? get() = selected ?: parse(typed)?.takeIf { it >= choices.minimum }
}

@Composable
private fun rememberStepState(
    request: SkyjoEndRequest,
    choices: SkyjoStepChoices?,
    parse: (String) -> Int?,
): StepState? {
    val selected = rememberSaveable(request) { mutableStateOf(choices?.default) }
    val typed = rememberSaveable(request) { mutableStateOf("") }
    return choices?.let { StepState(it, selected, typed, parse) }
}

@Composable
private fun StepSection(
    state: StepState,
    hint: String,
    label: String,
    choiceLabel: @Composable (SkyjoStepChoices.Choice) -> String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.selectableGroup()) {
        Text(text = hint, style = MaterialTheme.typography.bodyMedium)
        state.choices.choices.forEach { choice ->
            ChoiceLine(choiceLabel(choice), selected = state.selected == choice.value, enabled = choice.valid) {
                state.selected = choice.value
            }
        }
        ChoiceLine(stringResource(Res.string.option_other), selected = state.selected == null, enabled = true) {
            state.selected = null
        }
        if (state.selected == null) {
            OutlinedTextField(
                value = state.typed,
                onValueChange = { state.typed = digitsOnly(it, MAX_DIGITS) },
                label = { Text(label) },
                isError = state.typed.isNotEmpty() && state.value == null,
                singleLine = true,
                keyboardOptions = numberKeyboard,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private const val MAX_DIGITS = 4
