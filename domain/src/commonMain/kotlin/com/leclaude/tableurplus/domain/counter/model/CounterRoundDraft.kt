package com.leclaude.tableurplus.domain.counter.model

import com.leclaude.tableurplus.domain.model.PlayerId

/**
 * Saisie de la manche en cours, pas encore validée. Enregistrée pour survivre à la fermeture de l'application ;
 * effacée quand la manche est validée.
 */
data class CounterRoundDraft(val scores: Map<PlayerId, Int> = emptyMap()) {
    companion object {
        val EMPTY = CounterRoundDraft()
    }
}
