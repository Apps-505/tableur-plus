package com.leclaude.tableurplus.feature.counter.game

import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.feature.game.FinishedGameActions
import kotlin.Unit

/** Actions de l'écran d'une partie. */
data class CounterGameActions(
    val onBack: () -> Unit = {},
    val onEnterRound: () -> Unit = {},
    val onCorrectLastRound: () -> Unit = {},
    val onEditGame: () -> Unit = {},
    val onFinish: () -> Unit = {},
    val onDuplicate: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val finished: FinishedGameActions = FinishedGameActions(),
    val onConfirmEnd: (CounterEnd) -> Unit = {},
    val onDismissEnd: () -> Unit = {},
)
