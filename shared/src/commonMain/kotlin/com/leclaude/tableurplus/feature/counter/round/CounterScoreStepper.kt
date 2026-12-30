package com.leclaude.tableurplus.feature.counter.round

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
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
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.entry_step_down
import com.leclaude.tableurplus.resources.entry_step_up
import com.leclaude.tableurplus.ui.components.NumberFieldChain
import com.leclaude.tableurplus.ui.components.numberKeyboard
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource

/**
 * Score d'un joueur, en un seul bloc : la case, à remplir au clavier, entre « − » et « + ». Son contenu part de
 * [value], puis chaque changement est annoncé par [onValue].
 */
@Composable
internal fun CounterScoreStepper(
    chain: NumberFieldChain,
    player: PlayerId,
    name: String,
    value: String,
    onValue: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberTextFieldState(value)
    val report by rememberUpdatedState(onValue)
    LaunchedEffect(state) { snapshotFlow { state.text.toString() }.collect { report(it) } }
    val step = { delta: Int ->
        state.setTextAndPlaceCursorAtEnd(CounterRoundEntryLogic.step(state.text.toString(), delta))
    }
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Box(modifier = modifier.size(width = 134.dp, height = TOUCH_HEIGHT.dp)) {
        Row(modifier = Modifier.fillMaxSize()) {
            StepKey(
                sign = "−",
                description = stringResource(Res.string.entry_step_down, name),
                shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
                onStep = { step(-1) },
            )
            ScoreField(chain, player, name, state, interactions, Modifier.weight(1f))
            StepKey(
                sign = "+",
                description = stringResource(Res.string.entry_step_up, name),
                shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
                onStep = { step(1) },
            )
        }
        // Dessiné par-dessus : le contour fait le tour des touches et de la case.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(BLOCK_HEIGHT.dp)
                .border(
                    width = if (focused) 2.dp else 1.dp,
                    color = if (focused) colors.primary else colors.outline,
                    shape = shape,
                ),
        )
    }
}

/** Touche dessinée sur la hauteur du bloc, sensible sur toute celle de la ligne. */
@Composable
private fun StepKey(sign: String, description: String, shape: Shape, onStep: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 36.dp, height = TOUCH_HEIGHT.dp)
            .clickable(role = Role.Button, onClick = onStep)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick {
                    onStep()
                    true
                }
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(BLOCK_HEIGHT.dp)
                .background(colors.primaryContainer, shape),
        ) {
            Text(sign, style = ScoreTextStyle.copy(fontSize = 18.sp), color = colors.onPrimaryContainer)
        }
    }
}

/** Case plus basse qu'un champ ordinaire ; Entrée passe à la suivante, comme dans les autres saisies. */
@Composable
private fun ScoreField(
    chain: NumberFieldChain,
    player: PlayerId,
    name: String,
    state: TextFieldState,
    interactions: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    val last = chain.isLast(player)
    BasicTextField(
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        inputTransformation = ReadableScore,
        outputTransformation = RealMinus,
        textStyle = ScoreTextStyle.copy(fontSize = 17.sp, textAlign = TextAlign.Center, color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        interactionSource = interactions,
        keyboardOptions = numberKeyboard.copy(imeAction = if (last) ImeAction.Done else ImeAction.Next),
        onKeyboardAction = { if (last) focusManager.clearFocus() else chain.goToNext(player) },
        decorator = { inner -> Box(contentAlignment = Alignment.Center) { inner() } },
        modifier = modifier
            .fillMaxHeight()
            .focusRequester(chain.requester(player))
            .onFocusChanged { if (it.isFocused && chain.isArriving(player)) state.edit { selectAll() } }
            .semantics { contentDescription = name },
    )
}

/** Refuse ce qui n'est pas un score, au fil de la frappe. */
private val ReadableScore = InputTransformation {
    val typed = asCharSequence().toString()
    val cleaned = CounterRoundEntryLogic.clean(typed, before = originalText.toString())
    if (cleaned != typed) replace(0, length, cleaned)
}

/** Montre « -26 » avec un vrai signe moins, comme les totaux ; le texte tapé ne change pas. */
private val RealMinus = OutputTransformation {
    if (asCharSequence().startsWith('-')) replace(0, 1, "−")
}

private const val TOUCH_HEIGHT = 48
private const val BLOCK_HEIGHT = 40
