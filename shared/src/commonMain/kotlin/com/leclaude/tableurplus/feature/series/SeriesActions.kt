package com.leclaude.tableurplus.feature.series

import com.leclaude.tableurplus.ui.games.PlayableGame

/** Actions de l'écran d'une série. */
data class SeriesActions(
    val onBack: () -> Unit = {},
    val onNextGame: () -> Unit = {},
    val onOpenGame: (PlayableGame, Long) -> Unit = { _, _ -> },
    val onRemoveGame: (Long) -> Unit = {},
    val onShowPicker: (Boolean) -> Unit = {},
    val onPick: (Long) -> Unit = {},
    val onAddPicked: () -> Unit = {},
    val onShowRename: (Boolean) -> Unit = {},
    val onRename: (String) -> Unit = {},
    val onDelete: () -> Unit = {},
)
