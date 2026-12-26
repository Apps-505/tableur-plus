package com.leclaude.tableurplus.domain.skyjo.model

import com.leclaude.tableurplus.domain.model.PlayerId

/**
 * Saisie de la manche en cours, pas encore validée. Enregistrée pour survivre à la fermeture de l'application ;
 * effacée quand la manche est validée.
 */
data class SkyjoRoundDraft(val scores: Map<PlayerId, Int> = emptyMap(), val closer: PlayerId? = null) {
    /** Joueurs cités dans la saisie. */
    val players: Set<PlayerId> get() = scores.keys + listOfNotNull(closer)

    companion object {
        val EMPTY = SkyjoRoundDraft()
    }
}
