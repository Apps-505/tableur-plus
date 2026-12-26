package com.leclaude.tableurplus.feature.papayoo.round

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit

/** Actions de l'écran de début de manche. */
data class PapayooRoundStartActions(
    val onBack: () -> Unit = {},
    val onSuit: (PapayooSuit) -> Unit = {},
    val onRollDie: () -> Unit = {},
    val onBet: (PlayerId, Int?) -> Unit = { _, _ -> },
    val onContinue: () -> Unit = {},
)
