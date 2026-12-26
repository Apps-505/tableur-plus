package com.leclaude.tableurplus.feature.skyjo.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameLimits
import com.leclaude.tableurplus.feature.setup.VariantSwitch
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_rounds
import com.leclaude.tableurplus.resources.new_game_end
import com.leclaude.tableurplus.resources.new_game_end_limit
import com.leclaude.tableurplus.resources.new_game_end_rounds
import com.leclaude.tableurplus.resources.new_game_limit_error
import com.leclaude.tableurplus.resources.new_game_limit_points
import com.leclaude.tableurplus.resources.new_game_max_rounds
import com.leclaude.tableurplus.resources.new_game_rounds_error
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.NumberDialogTexts
import com.leclaude.tableurplus.ui.components.NumberOptions
import com.leclaude.tableurplus.ui.components.SectionTitle
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.Unit
import kotlin.collections.List

/** Fin de partie : limite de points (avec un nombre maximum de manches facultatif) ou nombre de manches. */
@Composable
fun SkyjoEndSection(end: SkyjoGameEnd, onEnd: (SkyjoGameEnd) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(stringResource(Res.string.new_game_end))
        ChoiceRow(
            options = listOf(
                false to stringResource(Res.string.new_game_end_limit),
                true to stringResource(Res.string.new_game_end_rounds),
            ),
            selected = end is SkyjoGameEnd.RoundCount,
            onSelect = { byRounds ->
                if (byRounds != end is SkyjoGameEnd.RoundCount) {
                    onEnd(
                        if (byRounds) {
                            SkyjoGameEnd.RoundCount(SkyjoGameLimits.DEFAULT_ROUND_COUNT)
                        } else {
                            SkyjoGameEnd.PointLimit()
                        },
                    )
                }
            },
        )
        when (end) {
            is SkyjoGameEnd.RoundCount -> RoundOptions(SkyjoEndChoices.ROUNDS, end.rounds) {
                onEnd(SkyjoGameEnd.RoundCount(it))
            }

            is SkyjoGameEnd.PointLimit -> {
                NumberOptions(
                    presets = SkyjoEndChoices.LIMITS,
                    value = end.limit,
                    onValue = { onEnd(end.copy(limit = it)) },
                    texts = NumberDialogTexts(
                        title = stringResource(Res.string.new_game_end_limit),
                        label = stringResource(Res.string.new_game_limit_points),
                        error = stringResource(Res.string.new_game_limit_error),
                    ),
                    parse = SkyjoEndChoices::parseLimit,
                )
                VariantSwitch(
                    title = stringResource(Res.string.new_game_max_rounds),
                    description = null,
                    checked = end.maxRounds != null,
                    onChecked = { on ->
                        onEnd(end.copy(maxRounds = if (on) SkyjoEndChoices.DEFAULT_MAX_ROUNDS else null))
                    },
                    contentPadding = 0.dp,
                )
                end.maxRounds?.let { max ->
                    RoundOptions(SkyjoEndChoices.MAX_ROUNDS, max) { onEnd(end.copy(maxRounds = it)) }
                }
            }
        }
    }
}

@Composable
private fun RoundOptions(presets: List<Int>, value: Int, onValue: (Int) -> Unit) {
    NumberOptions(
        presets = presets,
        value = value,
        onValue = onValue,
        texts = NumberDialogTexts(
            title = stringResource(Res.string.new_game_end_rounds),
            label = stringResource(Res.string.game_rounds),
            error = stringResource(Res.string.new_game_rounds_error),
        ),
        parse = SkyjoEndChoices::parseRounds,
    )
}
