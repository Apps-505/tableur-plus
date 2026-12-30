package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits

/** Distribution d'une manche (docs/REGLES.md, « Skull King »). Les manches sont numérotées à partir de 1. */
object SkullKingDealRules {

    /** À 8 joueurs, le paquet ne permet pas 9 cartes chacun. */
    private const val CARDS_AT_FULL_TABLE = 8

    /** Cartes de chaque joueur : autant que le numéro de la manche ; une manche de départage reprend la dernière. */
    fun cards(round: Int, playerCount: Int): Int {
        val fullTable = playerCount == SkullKingGameLimits.PLAYERS.last
        return minOf(round, if (fullTable) CARDS_AT_FULL_TABLE else SkullKingGameLimits.ROUNDS)
    }

    /** Donneur : il change à chaque manche, dans le sens horaire. */
    fun dealer(setup: SkullKingGameSetup, round: Int): PlayerId = setup.after(setup.firstDealer, round - 1)

    /** Premier joueur : le voisin de gauche du donneur. */
    fun starter(setup: SkullKingGameSetup, round: Int): PlayerId = setup.after(setup.firstDealer, round)

    private fun SkullKingGameSetup.after(player: PlayerId, steps: Int): PlayerId =
        players[(players.indexOf(player) + steps) % players.size]
}
