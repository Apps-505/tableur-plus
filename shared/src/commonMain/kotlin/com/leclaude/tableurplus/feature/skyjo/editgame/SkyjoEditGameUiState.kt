package com.leclaude.tableurplus.feature.skyjo.editgame

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.rules.EditError
import com.leclaude.tableurplus.domain.skyjo.rules.GameEdit
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEditing
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.feature.players.NameError
import kotlin.Boolean
import kotlin.Int
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map

/**
 * Saisie de l'écran « Modifier la partie ».
 *
 * @property seated joueurs présents à partir de la prochaine manche, dans l'ordre autour de la table.
 * @property arrivals score d'arrivée tapé pour chaque joueur qui arrive ou revient.
 */
data class EditGameForm(
    val seated: List<PlayerId>,
    val arrivals: Map<PlayerId, String>,
    val settings: SkyjoGameSettings,
)

/** Score de départ d'un joueur qui arrive ou revient. */
data class ArrivalUi(val text: String, val valid: Boolean)

/**
 * Joueur présent, avec sa couleur dans la partie.
 *
 * @property arrival renseigné s'il arrive ou revient.
 * @property eliminatedAt manche où il est sorti (Survie), avant la modification.
 */
data class EditSeatUi(val player: Player, val colorIndex: Int, val arrival: ArrivalUi?, val eliminatedAt: Int?)

/**
 * État de l'écran.
 *
 * @property nextRound numéro de la manche à partir de laquelle la modification vaut.
 * @property defaultArrival score d'arrivée proposé (moyenne des joueurs en jeu).
 * @property roundStarted la prochaine manche est commencée (scores ou joueur qui a fermé déjà saisis).
 * @property erasesDraft la modification effacera cette saisie : un de ses joueurs n'est plus en jeu.
 */
data class EditGameUi(
    val nextRound: Int,
    val seats: List<EditSeatUi>,
    val available: List<Player>,
    val settings: SkyjoGameSettings,
    val defaultArrival: Int,
    val errors: List<EditError>,
    val roundStarted: Boolean = false,
    val erasesDraft: Boolean = false,
) {
    val canSave: Boolean get() = errors.isEmpty()
}

data class SkyjoEditGameUiState(
    val loading: Boolean = true,
    val edit: EditGameUi? = null,
    val newPlayerDialog: Boolean = false,
    val nameError: NameError? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
)

/** Passage de la saisie à la modification du domaine, et état affiché (fonctions pures, testées). */
object EditGameLogic {
    const val ARRIVAL_DIGITS = 4

    /** Saisie de départ : la partie telle qu'elle est (changement déjà prévu compris). */
    fun initialForm(game: SkyjoSavedGame): EditGameForm {
        val progress = game.progress
        val pending = progress.changeBefore(progress.nextRound.number)
        return EditGameForm(
            seated = progress.setup.players,
            arrivals = pending?.arrivals.orEmpty().mapValues { it.value.toString() },
            settings = progress.setup.settings,
        )
    }

    /** Modification demandée ; un score d'arrivée illisible y manque, ce que [SkyjoGameEditing.validate] signale. */
    fun toEdit(form: EditGameForm, game: SkyjoSavedGame): GameEdit = GameEdit(
        players = form.seated,
        settings = form.settings,
        arrivals = arriving(form, game).mapNotNull { player ->
            arrivalText(form, game, player).toIntOrNull()?.let { player to it }
        }.toMap(),
    )

    fun map(form: EditGameForm, game: SkyjoSavedGame, players: List<Player>): EditGameUi {
        val byId = players.associateBy { it.id }
        val base = SkyjoGameEditing.base(game).progress
        val arriving = arriving(form, game)
        // Couleurs de la partie, puis suivantes pour les nouveaux venus, comme sur l'écran de la partie.
        val everyone = game.progress.allPlayers + form.seated.filterNot { it in game.progress.allPlayers }
        val edit = toEdit(form, game)
        val errors = SkyjoGameEditing.validate(edit, game)
        val roundStarted = game.validDraft != SkyjoRoundDraft.EMPTY
        return EditGameUi(
            nextRound = base.nextRound.number,
            seats = form.seated.mapNotNull { id ->
                val player = byId[id] ?: return@mapNotNull null
                val text = arrivalText(form, game, id)
                EditSeatUi(
                    player = player,
                    colorIndex = everyone.indexOf(id),
                    arrival = if (id in arriving) ArrivalUi(text, valid = text.toIntOrNull() != null) else null,
                    eliminatedAt = base.eliminations[id],
                )
            },
            available = players.filter { it.id !in form.seated },
            settings = form.settings,
            defaultArrival = SkyjoGameEditing.defaultArrivalScore(base),
            errors = errors,
            roundStarted = roundStarted,
            erasesDraft = roundStarted && errors.isEmpty() && !keepsDraft(edit, game),
        )
    }

    /** Vrai si la saisie en cours reste valable après la modification. */
    private fun keepsDraft(edit: GameEdit, game: SkyjoSavedGame): Boolean {
        val others = game.changes.filter { it.beforeRound <= game.records.size }
        val after = game.copy(changes = others + listOfNotNull(SkyjoGameEditing.change(edit, game)))
        return after.validDraft == game.draft
    }

    /** Joueurs qui arrivent ou reviennent : absents avant la prochaine manche. */
    private fun arriving(form: EditGameForm, game: SkyjoSavedGame): List<PlayerId> {
        val present = SkyjoGameEditing.base(game).progress.setup.players
        return form.seated.filterNot { it in present }
    }

    /** Score d'arrivée tapé pour [player], ou celui proposé par défaut. */
    private fun arrivalText(form: EditGameForm, game: SkyjoSavedGame, player: PlayerId): String =
        form.arrivals[player] ?: SkyjoGameEditing.defaultArrivalScore(SkyjoGameEditing.base(game).progress).toString()
}
