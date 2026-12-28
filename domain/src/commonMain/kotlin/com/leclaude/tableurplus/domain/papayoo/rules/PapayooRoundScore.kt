package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId

/** Issue d'un pari. */
sealed interface PapayooBetOutcome {
    val announced: Int

    /** Points ajoutés au score de la manche (négatifs si le pari est réussi). */
    val adjustment: Int

    data class Won(override val announced: Int) : PapayooBetOutcome {
        override val adjustment: Int get() = -announced
    }

    data class Lost(override val announced: Int, val penalty: Int) : PapayooBetOutcome {
        override val adjustment: Int get() = penalty
    }
}

/**
 * Détail du score d'un joueur pour une manche.
 *
 * @property trickPoints points des plis saisis.
 * @property basePoints points comptés après un éventuel Grand Chelem (0 pour son auteur, 250 pour les autres).
 * @property payooOneBonus −10 avec la variante « Payoo 1 bonus » pour qui a ramassé le 1, sinon 0.
 * @property revengePoints points ajoutés à qui subit une vengeance, sinon 0.
 */
data class PapayooPlayerRoundScore(
    val trickPoints: Int,
    val basePoints: Int,
    val payooOneBonus: Int,
    val bet: PapayooBetOutcome?,
    val revengePoints: Int = 0,
) {
    val total: Int get() = basePoints + payooOneBonus + (bet?.adjustment ?: 0) + revengePoints
}

/** Résultat d'une manche. [grandSlam] : auteur d'un Grand Chelem ; [revenge] : vengeance prise, s'il y en a une. */
data class PapayooRoundScore(
    val players: Map<PlayerId, PapayooPlayerRoundScore>,
    val grandSlam: PlayerId?,
    val revenge: PapayooRevengeTaken? = null,
) {
    fun totalOf(player: PlayerId): Int = players.getValue(player).total
}
