package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft

/** Fin d'une partie : date (en millisecondes) et arrêt manuel ou règle de fin remplie. */
data class SkyjoFinishState(val at: Long, val manual: Boolean)

/**
 * Une partie enregistrée, telle que la couche données la fournit.
 *
 * @property sourceGameId partie d'origine si celle-ci est une copie (partie dupliquée).
 * @property setup paramètres à la création ; ceux en vigueur sont dans [progress] (`progress.setup`).
 * @property changes changements de paramètres en cours de partie (voir [SkyjoGameEditing]).
 * @property usedKits joueurs qui ont utilisé leur kit de secours pendant la manche en cours.
 * @property draft saisie de la manche en cours, pas encore validée.
 * @property lastActivityAt dernière utilisation (création, reprise, manche ajoutée, corrigée ou supprimée).
 */
data class SkyjoSavedGame(
    val id: Long,
    val createdAt: Long,
    val setup: SkyjoGameSetup,
    val records: List<SkyjoRoundRecord>,
    val finish: SkyjoFinishState?,
    val sourceGameId: Long? = null,
    val usedKits: Set<PlayerId> = emptySet(),
    val lastActivityAt: Long = createdAt,
    val changes: List<SkyjoSetupChange> = emptyList(),
    val draft: SkyjoRoundDraft = SkyjoRoundDraft.EMPTY,
) {
    val progress: SkyjoGameProgress by lazy { SkyjoGameEngine.progress(setup, records, changes) }

    val isFinished: Boolean get() = finish != null

    /** Saisie en cours, vide si un de ses joueurs n'est plus en jeu (départ, élimination après une correction). */
    val validDraft: SkyjoRoundDraft
        get() = if (progress.nextRound.players.containsAll(draft.players)) draft else SkyjoRoundDraft.EMPTY
}

/** Partie en cours et fin de partie. */
object SkyjoGameLifecycle {

    /**
     * Partie en cours : parmi les parties non terminées,
     * celle utilisée en dernier ; à égalité, la plus récente.
     */
    fun current(games: List<SkyjoSavedGame>): SkyjoSavedGame? = games
        .filter { !it.isFinished }
        .maxWithOrNull(compareBy<SkyjoSavedGame> { maxOf(it.lastActivityAt, it.createdAt) }.thenBy { it.createdAt })

    /**
     * État de fin après l'ajout, la correction ou la suppression d'une manche.
     * Un arrêt manuel est conservé ; sinon la partie est terminée tant qu'une règle de fin est remplie.
     */
    fun finishAfterChange(progress: SkyjoGameProgress, current: SkyjoFinishState?, now: Long): SkyjoFinishState? =
        when {
            current?.manual == true -> current
            progress.isOver -> current ?: SkyjoFinishState(at = now, manual = false)
            else -> null
        }
}
