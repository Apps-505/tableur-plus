package com.leclaude.tableurplus.feature.papayoo.game

/** Actions de l'écran d'une partie. */
data class PapayooGameActions(
    val onBack: () -> Unit = {},
    val onNextRound: () -> Unit = {},
    val onEditLastRound: () -> Unit = {},
    val onEditGame: () -> Unit = {},
    val onFinish: () -> Unit = {},
    val onDeleteLastRound: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onDuplicate: () -> Unit = {},
    val onConfirmTarget: (Int) -> Unit = {},
    val onDismissTarget: () -> Unit = {},
)
