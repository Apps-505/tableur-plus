package com.leclaude.tableurplus.feature.papayoo.game

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.feature.game.ChartLimitTexts
import com.leclaude.tableurplus.feature.game.ScoreProgressCard
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_chart_target_above
import com.leclaude.tableurplus.resources.game_chart_zoom_target
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.Unit

/** Progression des scores vers la cible. */
@Composable
fun PapayooProgressCard(game: PapayooGameUi, selected: Int?, onSelect: (Int?) -> Unit) {
    ScoreProgressCard(
        gameId = game.gameId,
        allSeries = game.series,
        limit = game.target,
        limitTexts = ChartLimitTexts(
            above = stringResource(Res.string.game_chart_target_above, game.target),
            show = stringResource(Res.string.game_chart_zoom_target),
        ),
        selected = selected,
        onSelect = onSelect,
    )
}
