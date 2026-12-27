package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue

/** Cases d'une même carte, de haut en bas : la touche Entrée passe de l'une à la suivante. */
@Stable
class NumberFieldChain(private val keys: List<Any>) {
    private val requesters = keys.associateWith { FocusRequester() }

    /** Case où la touche Entrée vient d'amener ; null si elle a été touchée du doigt. */
    private var arriving: Any? = null

    internal fun requester(key: Any): FocusRequester = requesters.getValue(key)

    internal fun isLast(key: Any): Boolean = key == keys.last()

    internal fun goToNext(key: Any) {
        val next = keys.getOrNull(keys.indexOf(key) + 1) ?: return
        arriving = next
        requester(next).requestFocus()
        arriving = null
    }

    internal fun isArriving(key: Any): Boolean = key == arriving
}

/** @param keys une clé par case, dans l'ordre de l'écran. */
@Composable
fun rememberNumberFieldChain(keys: List<Any>): NumberFieldChain = remember(keys) { NumberFieldChain(keys) }

/**
 * Case d'un nombre, dans une [chain]. Entrée passe à la case suivante, déjà remplie ou non, et sélectionne son
 * contenu : taper le remplace. Sur la dernière case, elle ferme le clavier.
 *
 * @param onEnter appelé avant de quitter la case avec Entrée.
 */
@Composable
fun ChainedNumberField(
    chain: NumberFieldChain,
    fieldKey: Any,
    value: String,
    onValue: (String) -> Unit,
    modifier: Modifier = Modifier,
    onEnter: () -> Unit = {},
    isError: Boolean = false,
    textStyle: TextStyle? = null,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    // Garde le curseur ; le texte affiché reste toujours [value].
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    val shown = if (field.text == value) field else field.copy(text = value)
    OutlinedTextField(
        value = shown,
        onValueChange = {
            field = it
            if (it.text != value) onValue(it.text)
        },
        label = label,
        placeholder = placeholder,
        singleLine = true,
        isError = isError,
        textStyle = textStyle ?: LocalTextStyle.current,
        colors = colors,
        keyboardOptions = chainKeyboard(last = chain.isLast(fieldKey)),
        keyboardActions = KeyboardActions(
            onNext = {
                onEnter()
                chain.goToNext(fieldKey)
            },
            onDone = {
                onEnter()
                focusManager.clearFocus()
            },
        ),
        modifier = modifier
            .focusRequester(chain.requester(fieldKey))
            .onFocusChanged {
                if (it.isFocused && chain.isArriving(fieldKey)) {
                    field = shown.copy(selection = TextRange(0, value.length))
                }
            },
    )
}

private fun chainKeyboard(last: Boolean): KeyboardOptions =
    numberKeyboard.copy(imeAction = if (last) ImeAction.Done else ImeAction.Next)
