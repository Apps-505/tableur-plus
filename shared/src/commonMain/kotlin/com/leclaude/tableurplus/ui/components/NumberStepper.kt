package com.leclaude.tableurplus.ui.components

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
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle

/** Ce qu'une case accepte, au clavier et par ses touches. */
interface NumberStepperRules {
    /** Texte gardé quand [text] vient d'être tapé dans une case qui contenait [before]. */
    fun clean(text: String, before: String = ""): String

    /** Texte après un appui sur « − » ([direction] −1) ou « + » (1). */
    fun step(text: String, direction: Int): String
}

/** Textes lus à voix haute : la case, puis ses deux touches. */
data class NumberStepperLabels(val field: String, val down: String, val up: String)

/**
 * Nombre d'un joueur, en un seul bloc : la case, à remplir au clavier, entre « − » et « + ». Son contenu part de
 * [value], puis chaque changement est annoncé par [onValue]. [hint] : valeur d'une case vide, en gris.
 */
@Composable
internal fun NumberStepper(
    chain: NumberFieldChain,
    fieldKey: Any,
    labels: NumberStepperLabels,
    rules: NumberStepperRules,
    value: String,
    onValue: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
) {
    val state = rememberTextFieldState(value)
    val report by rememberUpdatedState(onValue)
    LaunchedEffect(state) { snapshotFlow { state.text.toString() }.collect { report(it) } }
    val step = { direction: Int ->
        state.setTextAndPlaceCursorAtEnd(rules.step(state.text.toString(), direction))
    }
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Box(modifier = modifier.size(width = 134.dp, height = TOUCH_HEIGHT.dp)) {
        Row(modifier = Modifier.fillMaxSize()) {
            StepKey(
                sign = "−",
                description = labels.down,
                shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
                onStep = { step(-1) },
            )
            NumberField(chain, fieldKey, labels.field, rules, state, interactions, hint, Modifier.weight(1f))
            StepKey(
                sign = "+",
                description = labels.up,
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
private fun NumberField(
    chain: NumberFieldChain,
    fieldKey: Any,
    label: String,
    rules: NumberStepperRules,
    state: TextFieldState,
    interactions: MutableInteractionSource,
    hint: String,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    val last = chain.isLast(fieldKey)
    val textStyle = ScoreTextStyle.copy(fontSize = 17.sp, textAlign = TextAlign.Center, color = colors.onSurface)
    BasicTextField(
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        inputTransformation = remember(rules) { cleaning(rules) },
        outputTransformation = RealMinus,
        textStyle = textStyle,
        cursorBrush = SolidColor(colors.primary),
        interactionSource = interactions,
        keyboardOptions = numberKeyboard.copy(imeAction = if (last) ImeAction.Done else ImeAction.Next),
        onKeyboardAction = { if (last) focusManager.clearFocus() else chain.goToNext(fieldKey) },
        decorator = { inner ->
            Box(contentAlignment = Alignment.Center) {
                if (state.text.isEmpty()) Text(hint, style = textStyle, color = colors.onSurfaceVariant)
                inner()
            }
        },
        modifier = modifier
            .fillMaxHeight()
            .focusRequester(chain.requester(fieldKey))
            .onFocusChanged { if (it.isFocused && chain.isArriving(fieldKey)) state.edit { selectAll() } }
            .semantics { contentDescription = label },
    )
}

/** Refuse ce que [rules] n'accepte pas, au fil de la frappe. */
private fun cleaning(rules: NumberStepperRules) = InputTransformation {
    val typed = asCharSequence().toString()
    val cleaned = rules.clean(typed, before = originalText.toString())
    if (cleaned != typed) replace(0, length, cleaned)
}

/** Montre « -26 » avec un vrai signe moins, comme les totaux ; le texte tapé ne change pas. */
private val RealMinus = OutputTransformation {
    if (asCharSequence().startsWith('-')) replace(0, 1, "−")
}

private const val TOUCH_HEIGHT = 48
private const val BLOCK_HEIGHT = 40
