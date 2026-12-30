package com.leclaude.tableurplus.domain.counter.model

/** Bornes de tous les compteurs (docs/REGLES.md, « Compteur libre »). */
object CounterLimits {
    val PLAYERS = 2..8

    /** Points d'un joueur à une manche. */
    val ROUND_SCORE = -9_999..9_999

    /** Score de fin. */
    val TARGET = 1..99_999

    /** Nombre de manches d'une partie. */
    val ROUNDS = 1..99
}
