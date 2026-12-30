package com.leclaude.tableurplus.feature.skullking.round

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.skull_king_step_down
import com.leclaude.tableurplus.resources.skull_king_step_up
import com.leclaude.tableurplus.ui.components.NumberFieldChain
import com.leclaude.tableurplus.ui.components.NumberStepper
import com.leclaude.tableurplus.ui.components.NumberStepperLabels
import org.jetbrains.compose.resources.stringResource

/** Mise, plis ou bonus d'un joueur ; [name] : « Mise de Camille ». */
@Composable
internal fun SkullKingStepper(
    chain: NumberFieldChain,
    fieldKey: Any,
    name: String,
    value: String,
    rules: SkullKingStepperRules,
    onValue: (String) -> Unit,
    hint: String = "",
) = NumberStepper(
    chain = chain,
    fieldKey = fieldKey,
    labels = NumberStepperLabels(
        field = name,
        down = stringResource(Res.string.skull_king_step_down, name, rules.step),
        up = stringResource(Res.string.skull_king_step_up, name, rules.step),
    ),
    rules = rules,
    value = value,
    onValue = onValue,
    hint = hint,
)
