package com.leclaude.tableurplus.feature.stats

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.ui.games.ShownGame
import kotlin.String

/** Jeu affiché à l'ouverture des statistiques d'un joueur, dans l'adresse de l'écran. */
object StatsArguments {
    /** Nom de l'argument de navigation (propriété de la destination). */
    const val SELECTED_GAME = "selectedGame"

    /** Valeur de l'argument pour tous les jeux. */
    const val ALL_GAMES = ""

    fun of(game: ShownGame?): String = game?.key ?: ALL_GAMES

    /** [ShownGame.key] du jeu choisi ; null : tous les jeux. */
    fun selected(savedStateHandle: SavedStateHandle): String? =
        savedStateHandle.get<String>(SELECTED_GAME)?.takeIf { it != ALL_GAMES }
}
