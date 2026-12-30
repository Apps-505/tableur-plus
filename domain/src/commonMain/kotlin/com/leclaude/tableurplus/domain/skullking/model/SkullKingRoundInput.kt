package com.leclaude.tableurplus.domain.skullking.model

import com.leclaude.tableurplus.domain.model.PlayerId

/**
 * Manche d'un joueur.
 *
 * @property bid plis annoncés.
 * @property tricks plis remportés.
 * @property bonus total des bonus, en points.
 */
data class SkullKingPlayerRound(val bid: Int, val tricks: Int, val bonus: Int = 0) {
    /** Vrai si la mise est réussie, mise à zéro comprise. */
    val isMade: Boolean get() = bid == tricks
}

/** Saisie d'une manche : ce qu'a fait chaque joueur. */
data class SkullKingRoundInput(val players: Map<PlayerId, SkullKingPlayerRound>)
