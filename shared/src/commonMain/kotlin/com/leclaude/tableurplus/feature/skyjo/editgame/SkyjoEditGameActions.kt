package com.leclaude.tableurplus.feature.skyjo.editgame

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import kotlin.Boolean
import kotlin.Int
import kotlin.String
import kotlin.Unit

/** Actions de l'écran « Modifier la partie ». */
data class SkyjoEditGameActions(
    val onBack: () -> Unit = {},
    val onSeat: (PlayerId) -> Unit = {},
    val onUnseat: (PlayerId) -> Unit = {},
    val onMoveSeat: (PlayerId, PlayerId) -> Unit = { _, _ -> },
    val onShiftSeat: (PlayerId, Int) -> Unit = { _, _ -> },
    val onArrival: (PlayerId, String) -> Unit = { _, _ -> },
    val onSettings: (SkyjoGameSettings) -> Unit = {},
    val onShowNewPlayerDialog: (Boolean) -> Unit = {},
    val onAddNewPlayer: (name: String, icon: String) -> Unit = { _, _ -> },
    val onSave: () -> Unit = {},
)
