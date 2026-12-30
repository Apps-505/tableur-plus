package com.leclaude.tableurplus.domain.skullking.model

/** Bornes communes à toutes les parties (docs/REGLES.md, « Skull King »). */
object SkullKingGameLimits {
    val PLAYERS = 2..8

    /** Manches d'une partie, avant tout départage. */
    const val ROUNDS = 10

    /** Un total de bonus est un multiple de ce pas. */
    const val BONUS_STEP = 10

    /** Tous les bonus d'une manche pour un seul joueur : les 14 (50), deux sirènes (40) et cinq pirates (150). */
    const val MAX_BONUS = 240
}
