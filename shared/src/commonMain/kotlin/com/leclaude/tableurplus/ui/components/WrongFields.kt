package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.number_range_error
import org.jetbrains.compose.resources.stringResource

/** Cases dont le contenu est refusé : tant qu'il en reste une, le bouton de l'écran est bloqué. */
@Stable
class WrongFields {
    private val keys = mutableStateListOf<Any>()

    val isEmpty: Boolean get() = keys.isEmpty()

    /** À appeler dans la case [key] ; une case qui disparaît de l'écran ne bloque plus rien. */
    @Composable
    fun Track(key: Any, wrong: Boolean) {
        DisposableEffect(this, key, wrong) {
            if (wrong) keys += key
            onDispose { if (wrong) keys -= key }
        }
    }
}

/** Nombre de [range] écrit dans [text], ou null. */
fun numberIn(range: IntRange, text: String): Int? = text.toIntOrNull()?.takeIf { it in range }

/** « Un nombre de 0 à 250 », sous une case. */
@Composable
fun NumberRangeError(range: IntRange, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(Res.string.number_range_error, range.first, range.last),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.End,
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}
