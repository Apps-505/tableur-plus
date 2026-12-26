package com.leclaude.tableurplus.feature.skyjo.round

import com.leclaude.tableurplus.domain.model.PlayerId
import kotlin.String
import kotlin.Unit

/** Actions de l'écran de saisie d'une manche. */
data class SkyjoRoundEntryActions(
    val onBack: () -> Unit = {},
    val onCloser: (PlayerId) -> Unit = {},
    val onScore: (PlayerId, String) -> Unit = { _, _ -> },
    val onToggleSign: (PlayerId) -> Unit = {},
    val onSave: () -> Unit = {},
)
