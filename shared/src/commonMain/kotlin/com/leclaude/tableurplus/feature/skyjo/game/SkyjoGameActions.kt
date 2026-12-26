package com.leclaude.tableurplus.feature.skyjo.game

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.GameEnd
import kotlin.Boolean
import kotlin.Unit

/** Actions de l'écran d'une partie. */
data class SkyjoGameActions(
    val onBack: () -> Unit = {},
    val onEnterRound: () -> Unit = {},
    val onCorrectLastRound: () -> Unit = {},
    val onEditGame: () -> Unit = {},
    val onKitUsed: (PlayerId, Boolean) -> Unit = { _, _ -> },
    val onFinish: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onDeleteLastRound: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onDuplicate: () -> Unit = {},
    val onConfirmEnd: (GameEnd) -> Unit = {},
    val onDismissEnd: () -> Unit = {},
)
