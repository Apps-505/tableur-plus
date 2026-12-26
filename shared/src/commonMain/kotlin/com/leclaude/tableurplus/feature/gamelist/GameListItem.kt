package com.leclaude.tableurplus.feature.gamelist

import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.collections.List

/** Partie d'une liste ; [leaders] : en tête ou gagnants, vide si aucune manche n'est jouée. */
data class GameListItem(
    val game: PlayableGame,
    val gameId: Long,
    val leaders: List<LeaderUi>,
    val finished: Boolean,
    val playerCount: Int,
    val roundsPlayed: Int,
    val savedAt: Long,
)

/** Joueur en tête ou gagnant, avec sa couleur dans la partie. */
data class LeaderUi(val name: String, val colorIndex: Int)
