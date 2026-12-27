package com.leclaude.tableurplus.feature.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.stats_all_games
import com.leclaude.tableurplus.ui.components.FilterButton
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource
import kotlin.Unit

/** Tous les jeux, ou un seul. */
@Composable
internal fun StatsGameChoice(selected: PlayableGame?, onSelect: (PlayableGame?) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.selectableGroup(),
    ) {
        FilterButton(stringResource(Res.string.stats_all_games), selected == null, onClick = { onSelect(null) })
        PlayableGame.entries.forEach { game ->
            FilterButton(
                label = stringResource(game.label),
                selected = selected == game,
                onClick = { onSelect(game) },
                icon = { GameIcon(game, size = 24.dp, described = false) },
            )
        }
    }
}
