package com.leclaude.tableurplus.feature.game

/** Suite d'une partie terminée. */
data class FinishedGameActions(
    val onNewGame: () -> Unit = {},
    val onStats: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onDuplicate: () -> Unit = {},
)
