package com.leclaude.tableurplus.feature.counter.round

import com.leclaude.tableurplus.domain.model.PlayerId

/** Actions de l'écran de saisie d'une manche. */
data class CounterRoundEntryActions(
    val onBack: () -> Unit = {},
    val onScore: (PlayerId, String) -> Unit = { _, _ -> },
    val onSave: () -> Unit = {},
    val onDeleteRound: () -> Unit = {},
)
