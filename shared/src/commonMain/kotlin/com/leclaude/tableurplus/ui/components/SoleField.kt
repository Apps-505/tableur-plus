package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Désigne la case d'une fenêtre où l'on tape aussitôt : le clavier s'ouvre une fois, dès que la fenêtre est prête.
 * Pas de nouveau au retour d'une autre fenêtre.
 */
@Composable
fun rememberOpeningFocus(): FocusRequester {
    val requester = remember { FocusRequester() }
    val ready = LocalWindowInfo.current.isWindowFocused
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(ready) {
        if (ready && !opened) {
            opened = true
            requester.requestFocus()
        }
    }
    return requester
}

/**
 * Nombre à taper, seule case d'une fenêtre. Le clavier s'ouvre avec elle, son contenu est sélectionné, et Entrée fait
 * comme le bouton : [onDone] ne valide que si le nombre est bon.
 */
@Composable
fun SoleNumberField(
    value: String,
    onValue: (String) -> Unit,
    label: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    maxDigits: Int = MAX_DIGITS,
    error: Boolean = false,
    errorText: String? = null,
) {
    val requester = rememberOpeningFocus()
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(0, value.length))) }
    OutlinedTextField(
        value = if (field.text == value) field else field.copy(text = value),
        onValueChange = {
            val digits = digitsOnly(it.text, maxDigits)
            field = it.copy(text = digits)
            if (digits != value) onValue(digits)
        },
        label = { Text(label) },
        isError = error,
        supportingText = if (error && errorText != null) {
            { Text(errorText) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = numberKeyboard.copy(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(requester),
    )
}

private const val MAX_DIGITS = 4
