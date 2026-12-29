package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId

/** Raisons pour lesquelles une saisie de manche ne peut pas être validée. */
sealed interface PapayooRoundError {
    /** Les points ne sont pas saisis pour tous les joueurs de la partie, ou pour un joueur inconnu. */
    data object PlayersMismatch : PapayooRoundError

    data class NegativePoints(val player: PlayerId) : PapayooRoundError

    /** La somme des points des plis doit faire 250. */
    data class WrongTotal(val actual: Int) : PapayooRoundError

    data object PayooOneHolderMissing : PapayooRoundError

    /** Variante « Vengeance » : il faut savoir qui a joué le Papayoo et qui l'a ramassé. */
    data object PapayooGiverMissing : PapayooRoundError

    data object PapayooHolderMissing : PapayooRoundError

    /** Le joueur désigné pour le Payoo 1 ou le Papayoo n'a pas assez de points pour l'avoir ramassé. */
    data class HolderWithoutPoints(val player: PlayerId) : PapayooRoundError

    /** Le joueur désigné pour le Papayoo et le Payoo 1 a 40 points : les deux cartes en font 41. */
    data class BothCardsWithoutPoints(val player: PlayerId) : PapayooRoundError

    data object BetsNotAllowed : PapayooRoundError

    data class InvalidBet(val player: PlayerId) : PapayooRoundError
}
