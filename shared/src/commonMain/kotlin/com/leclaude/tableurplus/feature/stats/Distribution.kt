package com.leclaude.tableurplus.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.rounds_count
import com.leclaude.tableurplus.resources.stats_distribution
import com.leclaude.tableurplus.ui.format.score
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.String
import kotlin.collections.List

/** Nombre de manches par tranche de scores ; les tranches les plus fréquentes ressortent. */
@Composable
internal fun Distribution(ranges: List<Pair<Int?, Int?>>, counts: List<Int>) {
    val most = counts.max()
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(Res.string.stats_distribution),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            ranges.forEachIndexed { index, range ->
                Bar(rangeLabel(range), counts[index], counts[index].toFloat() / most, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Bar(range: String, count: Int, part: Float, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val description = "$range : " + pluralStringResource(Res.plurals.rounds_count, count, count)
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(count.toString(), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Box(
            modifier = Modifier
                .padding(top = 4.dp, bottom = 6.dp)
                .fillMaxWidth()
                .height(maxOf(BarHeight * part, 2.dp))
                .background(if (part == 1f) colors.primary else colors.primary.copy(alpha = 0.3f), BarShape),
        )
        Text(
            text = range,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(8.sp, MaterialTheme.typography.labelSmall.fontSize, 0.5.sp),
        )
    }
}

/** « ≤ 0 », « 1–10 », « 61 + » ; « −40…−10 » si la tranche commence sous zéro, où un tiret se confondrait. */
private fun rangeLabel(range: Pair<Int?, Int?>): String {
    val (low, high) = range
    return when {
        low == null -> "≤ ${high?.let(::score)}"
        high == null -> "${score(low)} +"
        low < 0 -> "${score(low)}…${score(high)}"
        else -> "$low–$high"
    }
}

private val BarHeight = 84.dp
private val BarShape = RoundedCornerShape(5.dp)
