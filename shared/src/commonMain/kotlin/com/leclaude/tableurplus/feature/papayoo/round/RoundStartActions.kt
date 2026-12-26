package com.leclaude.tableurplus.feature.papayoo.round

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.Suit

/** Actions de l'écran de début de manche. */
data class RoundStartActions(
    val onBack: () -> Unit = {},
    val onSuit: (Suit) -> Unit = {},
    val onRollDie: () -> Unit = {},
    val onBet: (PlayerId, Int?) -> Unit = { _, _ -> },
    val onContinue: () -> Unit = {},
)
