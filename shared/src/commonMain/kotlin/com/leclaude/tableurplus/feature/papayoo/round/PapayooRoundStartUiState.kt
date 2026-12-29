package com.leclaude.tableurplus.feature.papayoo.round

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDealRules
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooPassPlanner
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame

/** Sens de l'écart à une manche : décalage vers la gauche (1 = voisin de gauche), ou aucun écart. */
sealed interface PapayooPassDirection {
    data object None : PapayooPassDirection

    data object Left : PapayooPassDirection

    data object Right : PapayooPassDirection

    /** Gauche + [extra] places. */
    data class LeftPlus(val extra: Int) : PapayooPassDirection

    companion object {
        fun of(offset: Int?, playerCount: Int, rotation: PapayooPassRotation?): PapayooPassDirection = when {
            offset == null -> None
            offset == 1 -> Left
            offset == playerCount - 1 && rotation !is PapayooPassRotation.Progressive -> Right
            else -> LeftPlus(offset - 1)
        }
    }
}

/** Un joueur à la table. [colorIndex] : sa couleur dans la partie (ordre d'arrivée). */
data class PapayooSeatUi(val id: PlayerId, val name: String, val colorIndex: Int)

data class PapayooPassUi(val from: PapayooSeatUi, val to: PapayooSeatUi)

/**
 * Début d'une manche : donneur, écart, couleur du Papayoo et paris.
 *
 * @property bets annonce de chaque joueur qui parie (les autres n'apparaissent pas).
 */
data class PapayooRoundStartUi(
    val gameId: Long,
    val roundNumber: Int,
    val dealer: String,
    val direction: PapayooPassDirection,
    val nextDirection: PapayooPassDirection,
    val cardsToPass: Int,
    val passes: List<PapayooPassUi>,
    val seats: List<PapayooSeatUi>,
    val papayooSuit: PapayooSuit?,
    val betsEnabled: Boolean,
    val bets: Map<PlayerId, Int>,
)

data class PapayooRoundStartUiState(val loading: Boolean = true, val round: PapayooRoundStartUi? = null) {
    /** Partie introuvable : l'écran se ferme. */
    val closed: Boolean get() = !loading && round == null
}

object PapayooRoundStartUiMapper {
    fun map(game: PapayooSavedGame, players: List<Player>): PapayooRoundStartUi {
        val names = players.associate { it.id to it.name }
        // Règles de la manche à jouer : joueurs présents, variantes, donneur et rang dans le cycle d'écart.
        val rules = game.progress.nextRound
        val seating = rules.players
        val seats = seating.map { id -> PapayooSeatUi(id, names[id].orEmpty(), game.progress.allPlayers.indexOf(id)) }
        val rotation = rules.variants.passRotation
        val direction = { passRound: Int ->
            PapayooPassDirection.of(
                PapayooPassPlanner.seatOffset(passRound, seating.size, rotation),
                seating.size,
                rotation,
            )
        }
        return PapayooRoundStartUi(
            gameId = game.id,
            roundNumber = rules.number,
            dealer = names[rules.dealer].orEmpty(),
            direction = direction(rules.passRound),
            nextDirection = direction(rules.passRound + 1),
            cardsToPass = PapayooDealRules.cardsToPass(seating.size),
            passes = rules.passes.map { pass ->
                PapayooPassUi(from = seats[seating.indexOf(pass.from)], to = seats[seating.indexOf(pass.to)])
            },
            seats = seats,
            papayooSuit = game.draft.papayooSuit,
            betsEnabled = rules.variants.bet != null,
            bets = game.draft.bets,
        )
    }
}
