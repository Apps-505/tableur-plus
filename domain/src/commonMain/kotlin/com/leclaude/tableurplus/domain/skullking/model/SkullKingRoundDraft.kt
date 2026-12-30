package com.leclaude.tableurplus.domain.skullking.model

import com.leclaude.tableurplus.domain.model.PlayerId

/**
 * Saisie de la manche en cours, pas encore validée. Enregistrée pour survivre à la fermeture de l'application ;
 * effacée quand la manche est validée.
 *
 * @property bidsConfirmed vrai si la manche est lancée : les mises sont faites, les plis restent à saisir.
 */
data class SkullKingRoundDraft(
    val bids: Map<PlayerId, Int> = emptyMap(),
    val bidsConfirmed: Boolean = false,
    val tricks: Map<PlayerId, Int> = emptyMap(),
    val bonuses: Map<PlayerId, Int> = emptyMap(),
    val krakenTrick: Boolean = false,
    val whaleTrick: Boolean = false,
) {
    /** Joueurs cités dans la saisie. */
    val players: Set<PlayerId> get() = bids.keys + tricks.keys + bonuses.keys

    companion object {
        val EMPTY = SkullKingRoundDraft()
    }
}
