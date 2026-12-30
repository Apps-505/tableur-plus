package com.leclaude.tableurplus.domain.counter.rules

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.model.PlayerId

/** Fin d'une partie : date (en millisecondes) et arrêt manuel ou règle de fin remplie. */
data class CounterFinishState(val at: Long, val manual: Boolean)

/**
 * Une partie enregistrée, telle que la couche données la fournit.
 *
 * @property end fin de cette partie, qui peut différer de celle proposée par [counter].
 * @property sourceGameId partie d'origine si celle-ci est une copie (partie dupliquée).
 * @property lastActivityAt dernière utilisation (création, reprise, manche ajoutée, corrigée ou supprimée).
 * @property draft saisie de la manche en cours, pas encore validée.
 */
data class CounterSavedGame(
    val id: Long,
    val createdAt: Long,
    val counter: Counter,
    val players: List<PlayerId>,
    val end: CounterEnd,
    val records: List<CounterRoundRecord>,
    val finish: CounterFinishState?,
    val sourceGameId: Long? = null,
    val lastActivityAt: Long = createdAt,
    val draft: CounterRoundDraft = CounterRoundDraft.EMPTY,
) {
    val progress: CounterGameProgress by lazy {
        CounterGameEngine.progress(CounterGameSetup(players, counter.order, end), records)
    }

    val isFinished: Boolean get() = finish != null
}

/** Fin et reprise d'une partie. */
object CounterGameLifecycle {

    /**
     * État de fin après l'ajout, la correction ou la suppression d'une manche. Un arrêt manuel est conservé ; sinon la
     * partie est terminée tant que sa règle de fin est remplie.
     */
    fun finishAfterChange(
        progress: CounterGameProgress,
        current: CounterFinishState?,
        now: Long,
    ): CounterFinishState? = when {
        current?.manual == true -> current
        progress.isOver -> current ?: CounterFinishState(at = now, manual = false)
        else -> null
    }

    /**
     * Fin d'une partie reprise ou copiée : [newEnd], ou celle d'avant si elle est null. Refusée si elle ne
     * laisse aucune manche à jouer.
     */
    fun endToContinue(progress: CounterGameProgress, newEnd: CounterEnd?): CounterEnd {
        val end = newEnd ?: progress.setup.end
        require(progress.canContinue(end)) { "Fin déjà atteinte : $end" }
        return end
    }
}
