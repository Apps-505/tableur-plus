package com.leclaude.tableurplus.feature.papayoo.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_target
import com.leclaude.tableurplus.resources.new_game_target_error
import com.leclaude.tableurplus.resources.new_game_target_hint
import com.leclaude.tableurplus.resources.new_game_target_points
import com.leclaude.tableurplus.ui.components.NumberDialogTexts
import com.leclaude.tableurplus.ui.components.NumberOptions
import com.leclaude.tableurplus.ui.components.SectionTitle
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.Unit

/** Score cible : valeurs courantes ou valeur libre. */
@Composable
fun PapayooTargetSection(target: Int, onTarget: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.new_game_target))
        NumberOptions(
            presets = PapayooTarget.PRESETS,
            value = target,
            onValue = onTarget,
            texts = NumberDialogTexts(
                title = stringResource(Res.string.new_game_target),
                label = stringResource(Res.string.new_game_target_points),
                error = stringResource(Res.string.new_game_target_error),
            ),
            parse = PapayooTarget::parse,
            maxDigits = PapayooTarget.MAX_DIGITS,
        )
        Text(
            text = stringResource(Res.string.new_game_target_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
