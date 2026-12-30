package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput

/** Fin d'une partie : date (en millisecondes) et arrêt manuel ou cible atteinte. */
data class PapayooFinishState(val at: Long, val manual: Boolean)

/**
 * Une partie enregistrée, telle que la couche données la fournit.
 *
 * @property sourceGameId partie d'origine si celle-ci est une copie (partie dupliquée).
 * @property setup paramètres à la création ; ceux en vigueur sont dans [progress] (`progress.setup`).
 * @property changes changements de paramètres en cours de partie (voir [PapayooGameEditing]).
 * @property draft saisie du début de la manche en cours (couleur du Papayoo, paris).
 * @property entry saisie de fin de la manche en cours, pas encore validée ; absente des sauvegardes.
 * @property lastActivityAt dernière utilisation (création, reprise, début de manche, manche ajoutée,
 *   corrigée ou supprimée) ; jamais avant [createdAt].
 */
data class PapayooSavedGame(
    val id: Long,
    val createdAt: Long,
    val setup: PapayooGameSetup,
    val records: List<PapayooRoundRecord>,
    val target: Int,
    val finish: PapayooFinishState?,
    val sourceGameId: Long? = null,
    val draft: PapayooRoundDraft = PapayooRoundDraft.EMPTY,
    val lastActivityAt: Long = createdAt,
    val changes: List<PapayooSetupChange> = emptyList(),
    val entry: PapayooEntryDraft = PapayooEntryDraft.EMPTY,
) {
    val progress: PapayooGameProgress by lazy { PapayooGameEngine.progress(setup, records, target, changes) }

    val isFinished: Boolean get() = finish != null

    /** Vrai si quelque chose est déjà saisi pour la manche en cours (début ou fin de manche). */
    val isRoundStarted: Boolean get() = !draft.isEmpty || !entry.isEmpty
}

/** Règles de fin, de reprise et de duplication d'une partie. */
object PapayooGameLifecycle {

    /**
     * Partie en cours : parmi les parties non terminées, celle utilisée en dernier ; à égalité, la plus récente.
     */
    fun current(games: List<PapayooSavedGame>): PapayooSavedGame? = games
        .filter { !it.isFinished }
        .maxWithOrNull(compareBy<PapayooSavedGame> { it.lastActivityAt }.thenBy { it.createdAt })

    /**
     * Manche telle que l'enregistrement de [input] la calculerait : la prochaine, ou la dernière si [correction].
     * Une manche corrigée garde sa cible.
     */
    fun preview(game: PapayooSavedGame, input: PapayooRoundInput, correction: Boolean): PapayooProgressRound {
        val records = if (correction) {
            game.records.dropLast(1) + game.records.last().copy(input = input)
        } else {
            game.records + PapayooRoundRecord(input, game.target)
        }
        return PapayooGameEngine.progress(game.setup, records, game.target, game.changes).rounds.last()
    }

    /**
     * État de fin après l'ajout, la correction ou la suppression d'une manche.
     * Un arrêt manuel est conservé ; sinon la partie est terminée tant que la cible est atteinte.
     */
    fun finishAfterChange(progress: PapayooGameProgress, current: PapayooFinishState?, now: Long): PapayooFinishState? =
        when {
            current?.manual == true -> current
            progress.isTargetReached -> current ?: PapayooFinishState(at = now, manual = false)
            else -> null
        }

    /** Plus petite cible acceptable pour reprendre (ou dupliquer) une partie : au-dessus de tous les scores. */
    fun minimumTarget(progress: PapayooGameProgress): Int = (progress.totals.values.maxOrNull() ?: 0) + 1

    /**
     * Cible à utiliser pour reprendre ou dupliquer une partie : [requested] si elle est fournie,
     * sinon la cible actuelle. Refusée si un score l'atteint déjà, car la partie s'arrêterait aussitôt.
     */
    fun targetForResume(progress: PapayooGameProgress, requested: Int?): Int {
        val target = requested ?: progress.target
        require(target >= minimumTarget(progress)) {
            "La cible doit dépasser le plus haut score (${minimumTarget(progress) - 1}) : $target"
        }
        return target
    }
}
