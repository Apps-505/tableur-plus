package com.leclaude.tableurplus.feature.skyjo.round

import com.leclaude.tableurplus.domain.model.PlayerId

/** Actions de l'écran de saisie d'une manche. */
data class SkyjoRoundEntryActions(
    val onBack: () -> Unit = {},
    val onCloser: (PlayerId) -> Unit = {},
    val onScore: (PlayerId, String) -> Unit = { _, _ -> },
    val onStep: (PlayerId, Int) -> Unit = { _, _ -> },
    val onSave: () -> Unit = {},
    val onDeleteRound: () -> Unit = {},
)
