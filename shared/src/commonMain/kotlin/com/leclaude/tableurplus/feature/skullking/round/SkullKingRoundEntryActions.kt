package com.leclaude.tableurplus.feature.skullking.round

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant

/**
 * Actions de l'écran de saisie d'une manche.
 *
 * @property onBidsConfirmed vrai : passer aux plis ; faux : revenir aux mises.
 */
data class SkullKingRoundEntryActions(
    val onBack: () -> Unit = {},
    val onBid: (PlayerId, String) -> Unit = { _, _ -> },
    val onBidsConfirmed: (Boolean) -> Unit = {},
    val onTricks: (PlayerId, String) -> Unit = { _, _ -> },
    val onBonus: (PlayerId, String) -> Unit = { _, _ -> },
    val onLostTrick: (SkullKingVariant, Boolean) -> Unit = { _, _ -> },
    val onSave: () -> Unit = {},
    val onDeleteRound: () -> Unit = {},
)
