package com.leclaude.tableurplus.feature.skyjo.round

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.entry_step_down
import com.leclaude.tableurplus.resources.entry_step_up
import com.leclaude.tableurplus.ui.components.numberKeyboard
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource

/** Score d'un joueur : à saisir au clavier, ou à ajuster de 1 avec les boutons de chaque côté. */
@Composable
internal fun SkyjoScoreStepper(
    name: String,
    value: String,
    impossible: Boolean,
    isLast: Boolean,
    onValue: (String) -> Unit,
    onStep: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton("−", stringResource(Res.string.entry_step_down, name), onStep = { onStep(-1) })
        OutlinedTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            isError = impossible,
            textStyle = ScoreTextStyle.copy(fontSize = 17.sp, textAlign = TextAlign.Center),
            keyboardOptions = numberKeyboard.copy(imeAction = if (isLast) ImeAction.Done else ImeAction.Next),
            modifier = Modifier
                .width(FIELD_WIDTH.dp)
                .semantics { contentDescription = name },
        )
        StepButton("+", stringResource(Res.string.entry_step_up, name), onStep = { onStep(1) })
    }
}

@Composable
private fun StepButton(sign: String, description: String, onStep: () -> Unit) {
    FilledTonalIconButton(
        onClick = onStep,
        shape = RoundedCornerShape(12.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = description
            role = Role.Button
            onClick {
                onStep()
                true
            }
        },
    ) { Text(sign, style = ScoreTextStyle.copy(fontSize = 20.sp)) }
}

/** La place de trois chiffres entre les marges du champ. */
private const val FIELD_WIDTH = 68
