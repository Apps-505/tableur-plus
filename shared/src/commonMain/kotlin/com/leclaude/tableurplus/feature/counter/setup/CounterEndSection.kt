package com.leclaude.tableurplus.feature.counter.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.counter_end_manual
import com.leclaude.tableurplus.resources.counter_end_manual_hint
import com.leclaude.tableurplus.resources.counter_end_rounds_hint
import com.leclaude.tableurplus.resources.counter_end_score
import com.leclaude.tableurplus.resources.counter_end_score_error
import com.leclaude.tableurplus.resources.counter_end_score_hint
import com.leclaude.tableurplus.resources.counter_end_score_label
import com.leclaude.tableurplus.resources.counter_end_score_title
import com.leclaude.tableurplus.resources.game_rounds
import com.leclaude.tableurplus.resources.new_game_end
import com.leclaude.tableurplus.resources.new_game_end_rounds
import com.leclaude.tableurplus.resources.new_game_rounds_error
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.NumberDialogTexts
import com.leclaude.tableurplus.ui.components.NumberOptions
import com.leclaude.tableurplus.ui.components.SectionTitle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private enum class CounterEndKind { SCORE, ROUNDS, MANUAL }

private val CounterEnd.kind: CounterEndKind
    get() = when (this) {
        is CounterEnd.Target -> CounterEndKind.SCORE
        is CounterEnd.RoundCount -> CounterEndKind.ROUNDS
        CounterEnd.Manual -> CounterEndKind.MANUAL
    }

/** Fin de partie, une seule : un score, un nombre de manches ou à la main, avec son explication. */
@Composable
fun CounterEndSection(end: CounterEnd, onEnd: (CounterEnd) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(stringResource(Res.string.new_game_end))
        ChoiceRow(
            options = listOf(
                CounterEndKind.SCORE to stringResource(Res.string.counter_end_score),
                CounterEndKind.ROUNDS to stringResource(Res.string.game_rounds),
                CounterEndKind.MANUAL to stringResource(Res.string.counter_end_manual),
            ),
            selected = end.kind,
            onSelect = { kind ->
                if (kind != end.kind) {
                    onEnd(
                        when (kind) {
                            CounterEndKind.SCORE -> CounterEndChoices.DEFAULT_TARGET
                            CounterEndKind.ROUNDS -> CounterEndChoices.DEFAULT_ROUNDS
                            CounterEndKind.MANUAL -> CounterEnd.Manual
                        },
                    )
                }
            },
        )
        when (end) {
            is CounterEnd.Target -> NumberOptions(
                presets = CounterEndChoices.TARGETS,
                value = end.score,
                onValue = { onEnd(CounterEnd.Target(it)) },
                texts = NumberDialogTexts(
                    title = stringResource(Res.string.counter_end_score_title),
                    label = stringResource(Res.string.counter_end_score_label),
                    error = stringResource(Res.string.counter_end_score_error),
                ),
                parse = CounterEndChoices::parseTarget,
                maxDigits = CounterEndChoices.TARGET_DIGITS,
            )

            is CounterEnd.RoundCount -> NumberOptions(
                presets = CounterEndChoices.ROUNDS,
                value = end.rounds,
                onValue = { onEnd(CounterEnd.RoundCount(it)) },
                texts = NumberDialogTexts(
                    title = stringResource(Res.string.new_game_end_rounds),
                    label = stringResource(Res.string.game_rounds),
                    error = stringResource(Res.string.new_game_rounds_error),
                ),
                parse = CounterEndChoices::parseRounds,
                maxDigits = CounterEndChoices.ROUNDS_DIGITS,
            )

            CounterEnd.Manual -> Unit
        }
        CounterHint(stringResource(counterEndHint(end)))
    }
}

/** Ce qui arrête la partie, en une phrase. */
internal fun counterEndHint(end: CounterEnd): StringResource = when (end) {
    is CounterEnd.Target -> Res.string.counter_end_score_hint
    is CounterEnd.RoundCount -> Res.string.counter_end_rounds_hint
    CounterEnd.Manual -> Res.string.counter_end_manual_hint
}

/** Explication en petit, sous un réglage. */
@Composable
internal fun CounterHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
