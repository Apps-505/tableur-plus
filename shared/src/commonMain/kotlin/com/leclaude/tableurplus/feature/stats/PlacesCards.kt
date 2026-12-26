package com.leclaude.tableurplus.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.stats_average_place_is
import com.leclaude.tableurplus.resources.stats_finished_games
import com.leclaude.tableurplus.resources.stats_no_finished_game
import com.leclaude.tableurplus.resources.stats_percent
import com.leclaude.tableurplus.resources.stats_recent_places
import com.leclaude.tableurplus.resources.stats_recent_places_hint
import com.leclaude.tableurplus.resources.wins_count
import com.leclaude.tableurplus.ui.format.decimal
import com.leclaude.tableurplus.ui.format.percent
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean
import kotlin.Int
import kotlin.collections.List

/** Part de victoires en anneau, nombre de victoires et place moyenne. */
@Composable
internal fun WinsCard(summary: PlacesUi) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        val average = summary.average
        if (average == null) {
            Text(
                text = stringResource(Res.string.stats_no_finished_game),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
            )
            return@Card
        }
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            WinsRing(percent(summary.wins, summary.places.size))
            Column {
                Text(
                    text = pluralStringResource(Res.plurals.wins_count, summary.wins, summary.wins),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = pluralStringResource(
                        Res.plurals.stats_finished_games,
                        summary.places.size,
                        summary.places.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(Res.string.stats_average_place_is, decimal(average)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun WinsRing(percent: Int) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(104.dp)
            .drawBehind {
                val stroke = Stroke(RingWidth.toPx(), cap = StrokeCap.Round)
                val inset = stroke.width / 2
                val arc = Size(size.width - stroke.width, size.height - stroke.width)
                val corner = Offset(inset, inset)
                drawArc(colors.surfaceVariant, RING_START, FULL_TURN, false, corner, arc, style = stroke)
                if (percent > 0) {
                    drawArc(
                        colors.primary,
                        RING_START,
                        DEGREES_PER_PERCENT * percent,
                        false,
                        corner,
                        arc,
                        style = stroke,
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) { Text(stringResource(Res.string.stats_percent, percent), style = ScoreTextStyle.copy(fontSize = 22.sp)) }
}

/** Places aux dernières parties terminées ; [showGames] : l'icône du jeu sous chacune. */
@Composable
internal fun RecentPlacesCard(places: List<PlaceUi>, showGames: Boolean) {
    val colors = MaterialTheme.colorScheme
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = pluralStringResource(Res.plurals.stats_recent_places, places.size, places.size),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                places.forEach { (place, game) ->
                    val first = place == 1
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.semantics(mergeDescendants = true) {},
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(if (first) colors.primary else colors.background, PlaceShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = place.toString(),
                                style = ScoreTextStyle.copy(fontSize = 18.sp),
                                color = if (first) colors.onPrimary else colors.onBackground,
                            )
                        }
                        if (showGames) GameIcon(game, size = 20.dp)
                    }
                }
            }
            if (places.size > 1) {
                Text(
                    text = stringResource(Res.string.stats_recent_places_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

private val RingWidth = 12.dp
private const val RING_START = -90f
private const val FULL_TURN = 360f
private const val DEGREES_PER_PERCENT = 3.6f
private val PlaceShape = RoundedCornerShape(12.dp)
