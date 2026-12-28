package com.leclaude.tableurplus.feature.papayoo.setup

import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.ui.components.digitsOnly
import com.leclaude.tableurplus.ui.components.numberKeyboard

/** Nombre de points d'une variante ; une valeur hors de [range] n'est pas retenue. */
@Composable
internal fun PapayooVariantPointsField(label: String, points: Int, range: IntRange, onPoints: (Int) -> Unit) {
    var text by rememberSaveable(points) { mutableStateOf(points.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { value ->
            text = digitsOnly(value, MAX_DIGITS)
            text.toIntOrNull()?.takeIf { it in range }?.let(onPoints)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = numberKeyboard,
        modifier = Modifier.width(FIELD_WIDTH.dp),
    )
}

private const val FIELD_WIDTH = 220
private const val MAX_DIGITS = 3
