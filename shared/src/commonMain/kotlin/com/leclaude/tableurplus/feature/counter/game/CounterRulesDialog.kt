package com.leclaude.tableurplus.feature.counter.game

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.feature.counter.setup.counterEndHint
import com.leclaude.tableurplus.feature.counter.setup.counterEndLabel
import com.leclaude.tableurplus.feature.game.RuleItem
import com.leclaude.tableurplus.feature.game.RulesDialog
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.counter_highest_wins
import com.leclaude.tableurplus.resources.new_game_end
import com.leclaude.tableurplus.resources.rules_lowest_wins
import org.jetbrains.compose.resources.stringResource
import kotlin.Unit

/** Rappel des règles : le compteur et qui gagne, puis ce qui termine la partie. */
@Composable
fun CounterRulesDialog(counter: Counter, end: CounterEnd, onDismiss: () -> Unit) {
    RulesDialog(onDismiss) {
        RuleItem(
            title = counter.name,
            text = stringResource(
                when (counter.order) {
                    ScoreOrder.HIGHEST_WINS -> Res.string.counter_highest_wins
                    ScoreOrder.LOWEST_WINS -> Res.string.rules_lowest_wins
                },
            ),
        )
        val label = counterEndLabel(end, counter.order).replaceFirstChar(Char::uppercase)
        RuleItem(stringResource(Res.string.new_game_end), "$label. " + stringResource(counterEndHint(end)))
    }
}
