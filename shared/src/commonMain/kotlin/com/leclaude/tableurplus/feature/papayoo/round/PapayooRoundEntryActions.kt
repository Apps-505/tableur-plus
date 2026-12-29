package com.leclaude.tableurplus.feature.papayoo.round

import com.leclaude.tableurplus.domain.model.PlayerId

/** Actions de l'écran de fin de manche. */
data class PapayooRoundEntryActions(
    val onBack: () -> Unit = {},
    val onMode: (PapayooEntryMode) -> Unit = {},
    val onTotal: (PlayerId, String) -> Unit = { _, _ -> },
    val onPapayooHolder: (PlayerId) -> Unit = {},
    val onPapayooGiver: (PlayerId) -> Unit = {},
    val onPayooOneHolder: (PlayerId) -> Unit = {},
    val onBet: (PlayerId, String) -> Unit = { _, _ -> },
    val onDetailPlayer: (PlayerId) -> Unit = {},
    val onTogglePayoo: (Int) -> Unit = {},
    val onToggleDetailPapayoo: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onDeleteRound: () -> Unit = {},
)
