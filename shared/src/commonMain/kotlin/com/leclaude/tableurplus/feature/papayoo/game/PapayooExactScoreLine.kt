package com.leclaude.tableurplus.feature.papayoo.game

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_exact_score
import org.jetbrains.compose.resources.stringResource

/** Sous une manche du tableau : le Score exact qui explique le nouveau total. */
@Composable
internal fun PapayooExactScoreLine(halving: PapayooHalvingRow, players: List<String>) {
    Text(
        text = stringResource(Res.string.game_exact_score, players[halving.player], halving.from, halving.to),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(start = 40.dp, bottom = 6.dp),
    )
}
