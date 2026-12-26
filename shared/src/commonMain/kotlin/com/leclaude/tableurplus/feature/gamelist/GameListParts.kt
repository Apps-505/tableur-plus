package com.leclaude.tableurplus.feature.gamelist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.home_in_progress
import com.leclaude.tableurplus.resources.home_no_round
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.format.leadersText
import com.leclaude.tableurplus.ui.format.winnersText
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import kotlin.String

/** « Camille en tête », « Paul a gagné », « Pas encore de manche ». */
@Composable
internal fun gameTitle(game: GameListItem): String {
    val names = game.leaders.map { it.name }
    return when {
        names.isEmpty() -> stringResource(Res.string.home_no_round)
        game.finished -> winnersText(names)
        else -> leadersText(names)
    }
}

/** À droite d'une partie : « En cours », ou l'icône couronnée du ou des gagnants. */
@Composable
internal fun GameOutcome(game: GameListItem, size: Dp) {
    val colors = MaterialTheme.colorScheme
    if (game.finished) {
        Row(horizontalArrangement = Arrangement.spacedBy(-WinnersOverlap)) {
            game.leaders.forEachIndexed { index, winner ->
                // Chaque pastille passe devant la suivante : les couronnes restent entières.
                val front = Modifier.zIndex(-index.toFloat())
                PlayerAvatar(winner.name, winner.colorIndex, front, size = size, winner = true)
            }
        }
    } else {
        Text(
            text = stringResource(Res.string.home_in_progress),
            color = colors.onPrimary,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .background(colors.primary, CircleShape)
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

/** Recouvrement des pastilles quand plusieurs joueurs gagnent. */
private val WinnersOverlap = 10.dp
