package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.GameMode
import com.leclaude.tableurplus.domain.skyjo.model.GameSettings

/**
 * Joueurs et réglages proposés à « Nouvelle partie ».
 *
 * @property players joueurs dans l'ordre autour de la table.
 */
data class NewGameSettings(val players: List<PlayerId>, val settings: GameSettings) {
    companion object {
        /** Réglages vierges : aucun joueur et le mode Classique. */
        val BLANK = NewGameSettings(emptyList(), GameMode.CLASSIC.settings)

        /** Ceux de la partie de [games] utilisée en dernier, tels qu'ils étaient à la fin ; null sans partie. */
        fun fromLast(games: List<SavedGame>): NewGameSettings? = games
            .maxWithOrNull(compareBy<SavedGame> { it.lastActivityAt }.thenBy { it.createdAt })
            ?.progress?.setup
            ?.let { NewGameSettings(it.players, it.settings) }
    }
}
