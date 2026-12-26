package com.leclaude.tableurplus.feature.papayoo.editgame

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants

/** Actions de l'écran « Modifier la partie ». */
data class PapayooEditGameActions(
    val onBack: () -> Unit = {},
    val onSeat: (PlayerId) -> Unit = {},
    val onUnseat: (PlayerId) -> Unit = {},
    val onMoveSeat: (PlayerId, PlayerId) -> Unit = { _, _ -> },
    val onShiftSeat: (PlayerId, Int) -> Unit = { _, _ -> },
    val onArrival: (PlayerId, String) -> Unit = { _, _ -> },
    val onDealer: (PlayerId) -> Unit = {},
    val onRotation: (PapayooDealerRotation) -> Unit = {},
    val onTarget: (String) -> Unit = {},
    val onVariantsEnabled: (Boolean) -> Unit = {},
    val onVariants: (PapayooVariants) -> Unit = {},
    val onShowNewPlayerDialog: (Boolean) -> Unit = {},
    val onAddNewPlayer: (name: String, icon: String) -> Unit = { _, _ -> },
    val onSave: () -> Unit = {},
)
