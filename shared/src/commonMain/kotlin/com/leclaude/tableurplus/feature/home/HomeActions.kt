package com.leclaude.tableurplus.feature.home

import com.leclaude.tableurplus.ui.games.PlayableGame

/** Actions de l'accueil, hors sauvegarde. */
data class HomeActions(
    val onNewGame: () -> Unit = {},
    val onOpenGame: (PlayableGame, Long) -> Unit = { _, _ -> },
    val onReplay: (PlayableGame, Long) -> Unit = { _, _ -> },
    val onSettings: () -> Unit = {},
)
