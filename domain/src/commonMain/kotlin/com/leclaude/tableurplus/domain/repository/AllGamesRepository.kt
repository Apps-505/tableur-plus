package com.leclaude.tableurplus.domain.repository

import com.leclaude.tableurplus.domain.games.SavedGame
import kotlinx.coroutines.flow.Flow

/**
 * Lecture commune des parties : seul endroit qui réunit celles de tous les jeux. Les écrans communs lisent les parties
 * ici ; ceux d'un jeu gardent le dépôt de leur jeu.
 */
interface AllGamesRepository {
    /** Toutes les parties, dans l'ordre de `GameType`, puis de la plus récente à la plus ancienne. */
    fun observeGames(): Flow<List<SavedGame>>
}
