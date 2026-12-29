package com.leclaude.tableurplus.feature.papayoo.editgame

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariantChoice
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDealRules
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooEditError
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEditing
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooTarget
import com.leclaude.tableurplus.feature.players.NameError

/**
 * Saisie de l'écran « Modifier la partie ».
 *
 * @property seated joueurs présents à partir de la prochaine manche, dans le sens des aiguilles d'une montre.
 * @property arrivals score d'arrivée tapé pour chaque joueur qui arrive ou revient.
 * @property dealer donneur de la prochaine manche ; null s'il faut le choisir (donneur retiré).
 */
data class PapayooEditGameForm(
    val seated: List<PlayerId>,
    val arrivals: Map<PlayerId, String>,
    val dealer: PlayerId?,
    val rotation: PapayooDealerRotation,
    val target: String,
    val variantChoice: PapayooVariantChoice,
)

/** Joueur de l'écran : présent (avec sa couleur dans la partie) ou proposé à l'ajout. */
data class PapayooEditSeatUi(
    val player: Player,
    val colorIndex: Int,
    val arriving: Boolean,
    val arrivalText: String,
    val arrivalValid: Boolean,
)

/**
 * État de l'écran.
 *
 * @property nextRound numéro de la manche à partir de laquelle la modification vaut.
 * @property roundStarted une manche est commencée (couleur du Papayoo ou paris saisis).
 * @property erasesDraft la modification effacera la saisie de cette manche (joueurs, ordre, donneur ou sens changent).
 * @property minimumTarget plus petite cible acceptée.
 * @property defaultArrival score d'arrivée proposé (moyenne des scores).
 */
data class PapayooEditGameUi(
    val nextRound: Int,
    val seats: List<PapayooEditSeatUi>,
    val available: List<Player>,
    val dealer: Player?,
    val rotation: PapayooDealerRotation,
    val target: String,
    val minimumTarget: Int,
    val targetValid: Boolean,
    val variantChoice: PapayooVariantChoice,
    val defaultArrival: Int,
    val roundStarted: Boolean,
    val erasesDraft: Boolean,
    val errors: List<PapayooEditError>,
) {
    val playerCountValid: Boolean get() = PapayooDealRules.isValidPlayerCount(seats.size)
    val canSave: Boolean get() = errors.isEmpty()
}

data class PapayooEditGameUiState(
    val loading: Boolean = true,
    val edit: PapayooEditGameUi? = null,
    val newPlayerDialog: Boolean = false,
    val nameError: NameError? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val saveFailed: Boolean = false,
) {
    /** Partie introuvable : l'écran se ferme. */
    val closed: Boolean get() = !loading && edit == null
}

/** Passage de la saisie à la modification du domaine, et état affiché (fonctions pures, testées). */
object PapayooEditGameLogic {

    /** Saisie de départ : la partie telle qu'elle est (changement déjà prévu compris). */
    fun initialForm(game: PapayooSavedGame): PapayooEditGameForm {
        val progress = game.progress
        val pending = progress.changeBefore(progress.nextRoundNumber)
        return PapayooEditGameForm(
            seated = progress.setup.players,
            arrivals = pending?.arrivals.orEmpty().mapValues { it.value.toString() },
            dealer = progress.nextRound.dealer,
            rotation = progress.setup.dealerRotation,
            target = game.target.toString(),
            variantChoice = PapayooVariantChoice(
                enabled = progress.setup.variants != PapayooVariants.NONE,
                variants = progress.setup.variants,
            ),
        )
    }

    /** Joueurs qui arrivent ou reviennent : absents avant la prochaine manche. */
    fun arriving(form: PapayooEditGameForm, game: PapayooSavedGame): List<PlayerId> {
        val present = PapayooGameEditing.base(game).progress.setup.players
        return form.seated.filterNot { it in present }
    }

    fun arrivalScore(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it >= 0 }

    /** Score d'arrivée tapé pour [player], ou celui proposé par défaut. */
    fun arrivalText(form: PapayooEditGameForm, game: PapayooSavedGame, player: PlayerId): String = form.arrivals[player]
        ?: PapayooGameEditing.defaultArrivalScore(PapayooGameEditing.base(game).progress).toString()

    /** Modification demandée, ou null tant qu'il manque le donneur, la cible ou un score d'arrivée. */
    fun toEdit(form: PapayooEditGameForm, game: PapayooSavedGame): PapayooGameEdit? {
        val target = PapayooTarget.parse(form.target)
        val arrivals = arriving(form, game).associateWith { arrivalScore(arrivalText(form, game, it)) }
        val dealer = form.dealer
        return if (dealer == null || target == null || arrivals.values.any { it == null }) {
            null
        } else {
            PapayooGameEdit(
                players = form.seated,
                variants = form.variantChoice.effective,
                nextDealer = dealer,
                dealerRotation = form.rotation,
                target = target,
                arrivals = arrivals.mapValues { requireNotNull(it.value) },
            )
        }
    }

    fun map(form: PapayooEditGameForm, game: PapayooSavedGame, players: List<Player>): PapayooEditGameUi {
        val byId = players.associateBy { it.id }
        val base = PapayooGameEditing.base(game).progress
        val arriving = arriving(form, game).toSet()
        val defaultArrival = PapayooGameEditing.defaultArrivalScore(base)
        val edit = toEdit(form, game)
        val minimumTarget = (
            form.seated.mapNotNull { id ->
                if (id in arriving) arrivalScore(arrivalText(form, game, id)) else base.totals[id]
            }.maxOrNull() ?: 0
            ) + 1
        val errors = edit?.let { PapayooGameEditing.validate(it, game) } ?: incomplete(form, game, arriving)
        val everyone = game.progress.allPlayers
        // Nouveaux venus : couleurs suivantes, dans l'ordre où ils sont ajoutés (comme sur l'écran de la partie).
        val newcomers = form.seated.filterNot { it in everyone }
        return PapayooEditGameUi(
            nextRound = base.nextRoundNumber,
            seats = form.seated.mapNotNull { id ->
                val player = byId[id] ?: return@mapNotNull null
                val text = arrivalText(form, game, id)
                PapayooEditSeatUi(
                    player = player,
                    colorIndex = everyone.indexOf(id).takeIf { it >= 0 } ?: (everyone.size + newcomers.indexOf(id)),
                    arriving = id in arriving,
                    arrivalText = text,
                    arrivalValid = arrivalScore(text) != null,
                )
            },
            available = players.filter { it.id !in form.seated },
            dealer = form.dealer?.let(byId::get),
            rotation = form.rotation,
            target = form.target,
            minimumTarget = minimumTarget,
            targetValid = PapayooTarget.parse(form.target)?.let { it >= minimumTarget } == true,
            variantChoice = form.variantChoice,
            defaultArrival = defaultArrival,
            roundStarted = game.isRoundStarted,
            erasesDraft = game.isRoundStarted && edit != null && !PapayooGameEditing.keepsDraft(edit, game),
            errors = errors,
        )
    }

    /** Erreurs d'une saisie incomplète (donneur, cible ou score d'arrivée manquant). */
    private fun incomplete(
        form: PapayooEditGameForm,
        game: PapayooSavedGame,
        arriving: Set<PlayerId>,
    ): List<PapayooEditError> = buildList {
        if (!PapayooDealRules.isValidPlayerCount(form.seated.size)) add(PapayooEditError.PlayerCount)
        if (form.dealer == null) add(PapayooEditError.DealerAbsent)
        if (PapayooTarget.parse(form.target) == null) add(PapayooEditError.TargetTooLow(1))
        if (arriving.any { arrivalScore(arrivalText(form, game, it)) == null }) add(PapayooEditError.Arrivals)
    }
}
