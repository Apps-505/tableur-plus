package com.leclaude.tableurplus.feature.skullking.game

import com.leclaude.tableurplus.feature.game.FinishedGameActions

/** Actions de l'écran d'une partie. */
data class SkullKingGameActions(
    val onBack: () -> Unit = {},
    val onEnterRound: () -> Unit = {},
    val onCorrectLastRound: () -> Unit = {},
    val onFinish: () -> Unit = {},
    val onDuplicate: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val finished: FinishedGameActions = FinishedGameActions(),
)
