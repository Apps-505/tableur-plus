package com.leclaude.tableurplus.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.feature.gamelist.GameOutcome
import com.leclaude.tableurplus.feature.gamelist.gameTitle
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_details
import com.leclaude.tableurplus.resources.game_replay
import com.leclaude.tableurplus.resources.ic_details
import com.leclaude.tableurplus.resources.ic_replay
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.SecondaryButton
import org.jetbrains.compose.resources.stringResource

/** Dernière partie, terminée : gagnants, date et cible, « Rejouer » et « Détails ». */
@Composable
internal fun FinishedGameCard(game: FinishedGameUi, now: Long, onReplay: () -> Unit, onDetails: () -> Unit) {
    val item = game.item
    LastGameCard(item.game, game.series, item.savedAt, game.settings, now, content = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GameOutcome(item, size = 52.dp)
            // Plusieurs gagnants : texte plus petit, pour laisser de la place aux dernières parties.
            val typography = MaterialTheme.typography
            Text(
                text = gameTitle(item),
                style = if (item.leaders.size > 1) typography.titleMedium else typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
        }
    }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val half = Modifier.weight(1f)
            ActionButton(stringResource(Res.string.game_replay), onReplay, half, Res.drawable.ic_replay)
            SecondaryButton(stringResource(Res.string.game_details), onDetails, half, Res.drawable.ic_details)
        }
    }
}
