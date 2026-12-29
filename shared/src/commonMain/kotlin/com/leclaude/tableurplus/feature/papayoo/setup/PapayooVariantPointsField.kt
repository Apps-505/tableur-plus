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
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.number_range_error
import com.leclaude.tableurplus.ui.components.WrongFields
import com.leclaude.tableurplus.ui.components.digitsOnly
import com.leclaude.tableurplus.ui.components.numberIn
import com.leclaude.tableurplus.ui.components.numberKeyboard
import org.jetbrains.compose.resources.stringResource

/** Nombre de points d'une variante ; hors de [range] ou vide, il est signalé et compte dans [wrongPoints]. */
@Composable
internal fun PapayooVariantPointsField(
    label: String,
    points: Int,
    range: IntRange,
    wrongPoints: WrongFields,
    onPoints: (Int) -> Unit,
) {
    var text by rememberSaveable(points) { mutableStateOf(points.toString()) }
    val wrong = numberIn(range, text) == null
    wrongPoints.Track(label, wrong)
    OutlinedTextField(
        value = text,
        onValueChange = { value ->
            text = digitsOnly(value, MAX_DIGITS)
            numberIn(range, text)?.let(onPoints)
        },
        label = { Text(label) },
        isError = wrong,
        supportingText = if (wrong) {
            { Text(stringResource(Res.string.number_range_error, range.first, range.last)) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = numberKeyboard,
        modifier = Modifier.width(FIELD_WIDTH.dp),
    )
}

private const val FIELD_WIDTH = 220
private const val MAX_DIGITS = 3
