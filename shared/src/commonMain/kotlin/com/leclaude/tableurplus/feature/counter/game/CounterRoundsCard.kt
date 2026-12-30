package com.leclaude.tableurplus.feature.counter.game

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.feature.counter.setup.counterEndLabel
import com.leclaude.tableurplus.feature.game.ChangeLine
import com.leclaude.tableurplus.feature.game.RoundsTable
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.change_end
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource
import kotlin.Unit

/** Tableau des manches ; seule la dernière se touche, pour la corriger. */
@Composable
internal fun CounterRoundsCard(game: CounterGameUi, onCorrect: () -> Unit) {
    RoundsTable(
        players = game.players,
        rounds = game.rounds.size,
        onCorrect = onCorrect,
        before = { round -> game.changes.firstOrNull { it.beforeRound == round }?.let { EndChange(it, game) } },
        footer = {
            // Changement décidé depuis la dernière manche : sa ligne n'attend pas la suivante.
            game.changes.firstOrNull { it.beforeRound > game.rounds.size }?.let { EndChange(it, game) }
        },
    ) { round, player -> Score(game.rounds[round - 1][player]) }
}

@Composable
private fun EndChange(change: CounterChangeRow, game: CounterGameUi) {
    val order = game.counter.order
    val text = stringResource(
        Res.string.change_end,
        counterEndLabel(change.from, order),
        counterEndLabel(change.to, order),
    )
    ChangeLine(change.beforeRound, listOf(text))
}

/** Score sur une ligne : à huit joueurs, « −9999 » rétrécit pour tenir dans sa colonne. */
@Composable
private fun Score(value: Int) {
    Text(
        text = score(value),
        style = ScoreTextStyle,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 14.sp, stepSize = 0.5.sp),
        modifier = Modifier.padding(start = 3.dp),
    )
}
