package com.leclaude.tableurplus.feature.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.history_duplicate
import com.leclaude.tableurplus.resources.history_resume
import com.leclaude.tableurplus.resources.home_new_game
import com.leclaude.tableurplus.resources.ic_duplicate
import com.leclaude.tableurplus.resources.ic_resume
import com.leclaude.tableurplus.resources.ic_stats
import com.leclaude.tableurplus.resources.stats_title
import com.leclaude.tableurplus.ui.components.ActionTile
import com.leclaude.tableurplus.ui.components.MainButton
import org.jetbrains.compose.resources.stringResource

/** « Nouvelle partie » en grand, puis « Statistiques », « Reprendre » et « Dupliquer » en cases. */
@Composable
internal fun FinishedGameButtons(actions: FinishedGameActions) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MainButton(stringResource(Res.string.home_new_game), actions.onNewGame)
        Row(
            modifier = Modifier.height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val tile = Modifier
                .weight(1f)
                .fillMaxHeight()
            ActionTile(Res.drawable.ic_stats, stringResource(Res.string.stats_title), actions.onStats, tile)
            ActionTile(Res.drawable.ic_resume, stringResource(Res.string.history_resume), actions.onResume, tile)
            ActionTile(
                Res.drawable.ic_duplicate,
                stringResource(Res.string.history_duplicate),
                actions.onDuplicate,
                tile,
            )
        }
    }
}
