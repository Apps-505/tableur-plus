package com.leclaude.tableurplus.feature.papayoo.game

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
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.history_duplicate
import com.leclaude.tableurplus.resources.history_resume
import com.leclaude.tableurplus.resources.option_other
import com.leclaude.tableurplus.resources.target_duplicate_title
import com.leclaude.tableurplus.resources.target_keep
import com.leclaude.tableurplus.resources.target_minimum
import com.leclaude.tableurplus.resources.target_other_label
import com.leclaude.tableurplus.resources.target_resume_title
import com.leclaude.tableurplus.resources.target_step
import com.leclaude.tableurplus.ui.components.ChoiceLine
import com.leclaude.tableurplus.ui.components.SoleNumberField
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.String
import kotlin.Unit
import kotlin.collections.List

/** Choix de la cible pour reprendre ou dupliquer : actuelle (si valable), +50, +100, +250 ou libre. */
@Composable
fun PapayooTargetDialog(request: PapayooTargetRequest, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    val choices = PapayooTargetChoices.of(request)
    var selected by rememberSaveable(request) { mutableStateOf(PapayooTargetChoices.default(request)) }
    var other by rememberSaveable(request) { mutableStateOf("") }
    val target = if (selected == null) PapayooTargetChoices.parse(other, request) else selected
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (request.action ==
                        PapayooTargetAction.RESUME
                    ) {
                        Res.string.target_resume_title
                    } else {
                        Res.string.target_duplicate_title
                    },
                ),
            )
        },
        text = {
            TargetChoicesContent(
                request,
                choices,
                selected,
                other,
                target,
                onSelect = { selected = it },
                onOther = { other = it },
                onDone = { target?.let(onConfirm) },
            )
        },
        confirmButton = {
            TextButton(onClick = { target?.let(onConfirm) }, enabled = target != null) {
                Text(
                    stringResource(
                        if (request.action ==
                            PapayooTargetAction.RESUME
                        ) {
                            Res.string.history_resume
                        } else {
                            Res.string.history_duplicate
                        },
                    ),
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
private fun TargetChoicesContent(
    request: PapayooTargetRequest,
    choices: List<PapayooTargetChoices.Choice>,
    selected: Int?,
    other: String,
    target: Int?,
    onSelect: (Int?) -> Unit,
    onOther: (String) -> Unit,
    onDone: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        // Téléphone couché : les choix défilent.
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .selectableGroup(),
    ) {
        Text(
            text = stringResource(Res.string.target_minimum, request.minimumTarget),
            style = MaterialTheme.typography.bodyMedium,
        )
        choices.forEach { choice ->
            val label = if (choice.step == 0) {
                stringResource(Res.string.target_keep, choice.target)
            } else {
                stringResource(Res.string.target_step, choice.target, choice.step)
            }
            ChoiceLine(label, selected = selected == choice.target, enabled = choice.valid) { onSelect(choice.target) }
        }
        ChoiceLine(stringResource(Res.string.option_other), selected = selected == null, enabled = true) {
            onSelect(null)
        }
        if (selected == null) {
            SoleNumberField(
                value = other,
                onValue = onOther,
                label = stringResource(Res.string.target_other_label),
                onDone = onDone,
                error = other.isNotEmpty() && target == null,
            )
        }
    }
}
