package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft

/** Fin d'une partie : date (en millisecondes) et arrêt manuel ou dernière manche jouée. */
data class SkullKingFinishState(val at: Long, val manual: Boolean)

/**
 * Une partie enregistrée, telle que la couche données la fournit.
 *
 * @property roundCount manches prévues : 10, puis une de plus à chaque départage.
 * @property sourceGameId partie d'origine si celle-ci est une copie (partie dupliquée).
 * @property lastActivityAt dernière utilisation (création, reprise, manche ajoutée, corrigée ou supprimée).
 * @property draft saisie de la manche en cours, pas encore validée ; absente des sauvegardes.
 */
data class SkullKingSavedGame(
    val id: Long,
    val createdAt: Long,
    val setup: SkullKingGameSetup,
    val records: List<SkullKingRoundRecord>,
    val finish: SkullKingFinishState?,
    val roundCount: Int = SkullKingGameLimits.ROUNDS,
    val sourceGameId: Long? = null,
    val lastActivityAt: Long = createdAt,
    val draft: SkullKingRoundDraft = SkullKingRoundDraft.EMPTY,
) {
    val progress: SkullKingGameProgress by lazy { SkullKingGameEngine.progress(setup, records, roundCount) }

    val isFinished: Boolean get() = finish != null
}

/** Fin et reprise d'une partie. */
object SkullKingGameLifecycle {

    /**
     * État de fin après l'ajout, la correction ou la suppression d'une manche. Un arrêt manuel est conservé ; sinon la
     * partie est terminée tant que toutes ses manches sont jouées.
     */
    fun finishAfterChange(
        progress: SkullKingGameProgress,
        current: SkullKingFinishState?,
        now: Long,
    ): SkullKingFinishState? = when {
        current?.manual == true -> current
        progress.isOver -> current ?: SkullKingFinishState(at = now, manual = false)
        else -> null
    }

    /** Manches prévues pour reprendre ou copier une partie : une de plus si toutes sont déjà jouées. */
    fun roundCountToContinue(progress: SkullKingGameProgress): Int =
        maxOf(progress.roundCount, progress.rounds.size + 1)

    /**
     * Manches prévues quand il en reste [left] après une suppression : le départage supprimé reste à jouer, ceux
     * d'après n'ont plus lieu d'être.
     */
    fun roundCountAfterDeletion(roundCount: Int, left: Int): Int =
        minOf(roundCount, maxOf(SkullKingGameLimits.ROUNDS, left + 1))
}
