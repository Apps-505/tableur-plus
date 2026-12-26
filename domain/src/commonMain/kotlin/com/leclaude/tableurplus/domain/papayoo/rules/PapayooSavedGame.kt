package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft

/** Fin d'une partie : date (en millisecondes) et arrêt manuel ou cible atteinte. */
data class FinishState(val at: Long, val manual: Boolean)

/**
 * Une partie enregistrée, telle que la couche données la fournit.
 *
 * @property sourceGameId partie d'origine si celle-ci est une copie (partie dupliquée).
 * @property setup paramètres à la création ; ceux en vigueur sont dans [progress] (`progress.setup`).
 * @property changes changements de paramètres en cours de partie (voir [GameEditing]).
 * @property draft saisie du début de la manche en cours (couleur du Papayoo, paris).
 * @property entry saisie de fin de la manche en cours, pas encore validée ; absente des sauvegardes.
 * @property lastActivityAt dernière utilisation (création, reprise, début de manche, manche ajoutée,
 *   corrigée ou supprimée) ; jamais avant [createdAt].
 */
data class PapayooSavedGame(
    val id: Long,
    val createdAt: Long,
    val setup: GameSetup,
    val records: List<RoundRecord>,
    val target: Int,
    val finish: FinishState?,
    val sourceGameId: Long? = null,
    val draft: PapayooRoundDraft = PapayooRoundDraft.EMPTY,
    val lastActivityAt: Long = createdAt,
    val changes: List<PapayooSetupChange> = emptyList(),
    val entry: PapayooEntryDraft = PapayooEntryDraft.EMPTY,
) {
    val progress: GameProgress by lazy { PapayooGameEngine.progress(setup, records, target, changes) }

    val isFinished: Boolean get() = finish != null

    /** Vrai si quelque chose est déjà saisi pour la manche en cours (début ou fin de manche). */
    val isRoundStarted: Boolean get() = !draft.isEmpty || !entry.isEmpty
}

/** Règles de fin, de reprise et de duplication d'une partie. */
object GameLifecycle {

    /**
     * Partie en cours : parmi les parties non terminées, celle utilisée en dernier ; à égalité, la plus récente.
     */
    fun current(games: List<PapayooSavedGame>): PapayooSavedGame? = games
        .filter { !it.isFinished }
        .maxWithOrNull(compareBy<PapayooSavedGame> { it.lastActivityAt }.thenBy { it.createdAt })

    /**
     * État de fin après l'ajout, la correction ou la suppression d'une manche.
     * Un arrêt manuel est conservé ; sinon la partie est terminée tant que la cible est atteinte.
     */
    fun finishAfterChange(progress: GameProgress, current: FinishState?, now: Long): FinishState? = when {
        current?.manual == true -> current
        progress.isTargetReached -> current ?: FinishState(at = now, manual = false)
        else -> null
    }

    /** Plus petite cible acceptable pour reprendre (ou dupliquer) une partie : au-dessus de tous les scores. */
    fun minimumTarget(progress: GameProgress): Int = (progress.totals.values.maxOrNull() ?: 0) + 1

    /**
     * Cible à utiliser pour reprendre ou dupliquer une partie : [requested] si elle est fournie,
     * sinon la cible actuelle. Refusée si un score l'atteint déjà, car la partie s'arrêterait aussitôt.
     */
    fun targetForResume(progress: GameProgress, requested: Int?): Int {
        val target = requested ?: progress.target
        require(target >= minimumTarget(progress)) {
            "La cible doit dépasser le plus haut score (${minimumTarget(progress) - 1}) : $target"
        }
        return target
    }
}
