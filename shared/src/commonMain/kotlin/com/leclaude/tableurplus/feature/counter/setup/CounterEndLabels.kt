package com.leclaude.tableurplus.feature.counter.setup

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.counter_end_manual_label
import com.leclaude.tableurplus.resources.end_limit
import com.leclaude.tableurplus.resources.end_rounds
import com.leclaude.tableurplus.resources.game_target
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Fin de partie à côté d'autres informations : « cible 1000 », « limite 100 » quand le plus petit total gagne,
 * « en 10 manches », « fin à la main ».
 */
@Composable
fun counterEndLabel(end: CounterEnd, order: ScoreOrder): String = when (end) {
    is CounterEnd.Target -> stringResource(
        when (order) {
            ScoreOrder.HIGHEST_WINS -> Res.string.game_target
            ScoreOrder.LOWEST_WINS -> Res.string.end_limit
        },
        end.score,
    )

    is CounterEnd.RoundCount -> pluralStringResource(Res.plurals.end_rounds, end.rounds, end.rounds)

    CounterEnd.Manual -> stringResource(Res.string.counter_end_manual_label)
}
