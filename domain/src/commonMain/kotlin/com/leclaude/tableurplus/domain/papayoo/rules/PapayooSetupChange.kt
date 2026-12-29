package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import kotlin.math.roundToInt

/**
 * Changement des paramètres d'une partie commencée, valable à partir de la manche [beforeRound].
 * Les manches déjà jouées gardent leurs règles.
 *
 * @property setup paramètres à partir de [beforeRound] : joueurs présents dans l'ordre autour de la table,
 *   variantes, donneur de la manche [beforeRound] (`firstDealer`) et sens de rotation.
 * @property arrivals score de départ de chaque joueur qui arrive ou revient dans la partie.
 * @property previousTarget cible avant le changement et [target] après, quand elle change.
 */
data class PapayooSetupChange(
    val beforeRound: Int,
    val setup: PapayooGameSetup,
    val arrivals: Map<PlayerId, Int> = emptyMap(),
    val previousTarget: Int? = null,
    val target: Int? = null,
) {
    init {
        require(beforeRound >= 1) { "Les manches sont numérotées à partir de 1 : $beforeRound" }
        require((previousTarget == null) == (target == null)) { "Cible avant et après attendues ensemble" }
    }
}

/**
 * Paramètres demandés sur l'écran « Modifier la partie ».
 *
 * @property players joueurs présents pour la suite, dans l'ordre autour de la table.
 * @property nextDealer donneur de la prochaine manche.
 * @property arrivals score de départ des joueurs qui arrivent ou reviennent.
 */
data class PapayooGameEdit(
    val players: List<PlayerId>,
    val variants: PapayooVariants,
    val nextDealer: PlayerId,
    val dealerRotation: PapayooDealerRotation,
    val target: Int,
    val arrivals: Map<PlayerId, Int>,
)

/** Erreurs d'une modification de partie. */
sealed interface PapayooEditError {
    data object PlayerCount : PapayooEditError

    data object DealerAbsent : PapayooEditError

    /** Un joueur atteint déjà la cible : elle doit valoir au moins [minimum]. */
    data class TargetTooLow(val minimum: Int) : PapayooEditError

    /** Score d'arrivée manquant, négatif, ou donné à un joueur déjà présent. */
    data object Arrivals : PapayooEditError

    /** Partie terminée : elle se reprend depuis l'historique. */
    data object Finished : PapayooEditError
}

/**
 * Règles de modification d'une partie commencée (voir docs/REGLES.md).
 *
 * Une modification vaut à partir de la prochaine manche. Si un changement est déjà prévu pour cette manche
 * (modification précédente, ou variantes et cible changées pendant la manche), la nouvelle modification le remplace :
 * elle se calcule toujours depuis l'état d'avant ce changement, la « base ».
 */
object PapayooGameEditing {

    /** Partie telle qu'avant le changement prévu pour la prochaine manche : base d'une modification. */
    fun base(game: PapayooSavedGame): PapayooSavedGame {
        val next = game.records.size + 1
        val pending = game.changes.firstOrNull { it.beforeRound == next } ?: return game
        return game.copy(changes = game.changes - pending, target = pending.previousTarget ?: game.target)
    }

    /** Score d'arrivée proposé : moyenne des scores des joueurs présents, arrondie à l'entier le plus proche. */
    fun defaultArrivalScore(base: PapayooGameProgress): Int =
        base.totals.values.takeIf { it.isNotEmpty() }?.average()?.roundToInt() ?: 0

    fun validate(edit: PapayooGameEdit, game: PapayooSavedGame): List<PapayooEditError> {
        val base = base(game).progress
        val arriving = edit.players.filterNot { it in base.setup.players }.toSet()
        return buildList {
            if (game.isFinished) add(PapayooEditError.Finished)
            if (!PapayooDealRules.isValidPlayerCount(edit.players.size) ||
                edit.players.distinct().size != edit.players.size
            ) {
                add(PapayooEditError.PlayerCount)
            }
            if (edit.nextDealer !in edit.players) add(PapayooEditError.DealerAbsent)
            if (edit.arrivals.keys != arriving || edit.arrivals.values.any { it < 0 }) add(PapayooEditError.Arrivals)
            val minimum = (edit.players.mapNotNull { edit.arrivals[it] ?: base.totals[it] }.maxOrNull() ?: 0) + 1
            if (edit.target < minimum) add(PapayooEditError.TargetTooLow(minimum))
        }
    }

    /**
     * Changement à enregistrer pour la prochaine manche, ou null si la modification ne change rien
     * par rapport à la base (le changement prévu est alors supprimé).
     */
    fun change(edit: PapayooGameEdit, game: PapayooSavedGame): PapayooSetupChange? {
        val errors = validate(edit, game)
        require(errors.isEmpty()) { "Modification invalide : $errors" }
        val baseGame = base(game)
        val base = baseGame.progress
        val setup = PapayooGameSetup(edit.players, edit.variants, edit.nextDealer, edit.dealerRotation)
        val unchanged = edit.players == base.setup.players &&
            edit.variants == base.setup.variants &&
            edit.nextDealer == base.nextRound.dealer &&
            edit.dealerRotation == base.setup.dealerRotation &&
            edit.target == baseGame.target
        if (unchanged) return null
        val targetChanged = edit.target != baseGame.target
        return PapayooSetupChange(
            beforeRound = base.nextRoundNumber,
            setup = setup,
            arrivals = edit.arrivals,
            previousTarget = baseGame.target.takeIf { targetChanged },
            target = edit.target.takeIf { targetChanged },
        )
    }

    /**
     * Vrai si la modification garde le début d'une manche commencée : elle ne touche que les variantes et la cible
     * (ni les joueurs, ni leur ordre, ni le donneur, ni le sens).
     */
    fun keepsDraft(edit: PapayooGameEdit, game: PapayooSavedGame): Boolean {
        val base = base(game).progress
        return edit.players == base.setup.players &&
            edit.nextDealer == base.nextRound.dealer &&
            edit.dealerRotation == base.setup.dealerRotation
    }

    /**
     * Début de manche à garder après la modification : intact si seules les variantes ou la cible changent
     * (sans les paris si ceux-ci sont désactivés), sinon effacé.
     */
    fun draftAfter(edit: PapayooGameEdit, game: PapayooSavedGame): PapayooRoundDraft = when {
        !keepsDraft(edit, game) -> PapayooRoundDraft.EMPTY
        edit.variants.bet == null -> game.draft.copy(bets = emptyMap())
        else -> game.draft
    }

    /** Saisie de fin de manche à garder après la modification : même règle que le début de manche. */
    fun entryAfter(edit: PapayooGameEdit, game: PapayooSavedGame): PapayooEntryDraft =
        if (keepsDraft(edit, game)) game.entry else PapayooEntryDraft.EMPTY

    /**
     * Début de manche encore valable avec les règles de la prochaine manche de [game] : effacé si un joueur qui a parié
     * n'y joue plus, et sans les paris si la variante « Pari » n'y est pas active, car elle les refuserait.
     */
    fun playableDraft(game: PapayooSavedGame): PapayooRoundDraft {
        val draft = game.draft
        // Sans pari, inutile de rejouer la partie.
        if (draft.bets.isEmpty()) return draft
        val next = game.progress.nextRound
        return when {
            !next.players.containsAll(draft.bets.keys) -> PapayooRoundDraft.EMPTY
            next.variants.bet == null -> draft.copy(bets = emptyMap())
            else -> draft
        }
    }
}
