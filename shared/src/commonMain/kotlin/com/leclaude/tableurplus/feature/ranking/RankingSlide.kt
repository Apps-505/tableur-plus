package com.leclaude.tableurplus.feature.ranking

import androidx.compose.animation.core.animate
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.Boolean
import kotlin.Float
import kotlin.math.abs

/** Nombre de parties et place moyenne, l'un ou l'autre visible selon [slide], commun à toutes les lignes. */
@Composable
internal fun SlidingCells(
    slide: ScrollState,
    games: String,
    place: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clearAndSetSemantics {}
            .width(SideWidth)
            // Le geste est pris par tout le tableau.
            .horizontalScroll(slide, enabled = false),
    ) {
        Figure(games, SideWidth, style)
        Figure(place, SideWidth, style)
    }
}

@Composable
internal fun Figure(text: String, width: Dp, style: TextStyle) = Text(
    text = text,
    style = style,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.End,
    maxLines = 1,
    modifier = Modifier.width(width),
)

/** Repère de glissement, sous la colonne qui change. */
@Composable
internal fun SlideMark(slide: ScrollState) {
    val slid by remember(slide) { derivedStateOf { slide.value * 2 > slide.maxValue } }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.End,
    ) {
        listOf(!slid, slid).forEach { shown -> Mark(shown) }
    }
}

@Composable
private fun Mark(shown: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .width(22.dp)
            .height(4.dp)
            .background(if (shown) colors.primary else colors.outlineVariant, CircleShape),
    )
}

/** Au lâcher, va jusqu'à une colonne entière : celle vers laquelle le geste est lancé, sinon la plus proche. */
internal class WholeColumn(private val slide: ScrollState) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val toPlace = if (abs(initialVelocity) > LAUNCHED) initialVelocity > 0 else slide.value * 2 > slide.maxValue
        val end = slide.maxValue.toFloat()
        var position = slide.value.toFloat()
        animate(position, if (toPlace) end else 0f, initialVelocity) { value, _ ->
            // Lancé vite, le ressort dépasse le bord, où le défilement s'arrête : ne pas compter ce dépassement.
            val next = value.coerceIn(0f, end)
            scrollBy(next - position)
            position = next
        }
        return 0f
    }
}

/** Vitesse d'un geste lancé, en pixels par seconde. */
private const val LAUNCHED = 200f
private val SideWidth = 52.dp
