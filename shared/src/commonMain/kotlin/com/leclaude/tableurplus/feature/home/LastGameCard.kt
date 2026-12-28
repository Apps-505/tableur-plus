package com.leclaude.tableurplus.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.feature.gamelist.GameSettingsUi
import com.leclaude.tableurplus.feature.gamelist.endText
import com.leclaude.tableurplus.feature.series.SeriesPlaceUi
import com.leclaude.tableurplus.feature.series.seriesPlaceText
import com.leclaude.tableurplus.ui.format.relativeDate
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource

/** Dernière partie utilisée : jeu et séries, [content], date et fin de partie, puis [buttons]. */
@Composable
internal fun LastGameCard(
    game: PlayableGame,
    series: List<SeriesPlaceUi>,
    savedAt: Long,
    settings: GameSettingsUi,
    now: Long,
    content: @Composable () -> Unit,
    buttons: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(colors.primaryContainer, colors.onPrimaryContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GameIcon(game, described = false)
                Column {
                    Text(
                        text = stringResource(game.label),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.primary,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (series.isNotEmpty()) SeriesLine(series)
                }
            }
            HorizontalDivider(color = colors.onPrimaryContainer.copy(alpha = 0.25f))
            content()
            Text(
                text = relativeDate(savedAt, now) + " · " + endText(settings),
                style = MaterialTheme.typography.bodyMedium,
            )
            buttons()
        }
    }
}

/** « Réveillon · partie 3 », ou les noms seuls s'il y a plusieurs séries. */
@Composable
private fun SeriesLine(series: List<SeriesPlaceUi>) {
    Text(
        text = series.singleOrNull()?.let { seriesPlaceText(it) } ?: series.joinToString(", ") { it.name },
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
