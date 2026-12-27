package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings

/**
 * Joueurs et réglages proposés à « Nouvelle partie ».
 *
 * @property players joueurs dans l'ordre autour de la table.
 */
data class SkyjoNewGameSettings(val players: List<PlayerId>, val settings: SkyjoGameSettings) {
    companion object {
        /** Réglages vierges : aucun joueur et le mode Classique. */
        val BLANK = SkyjoNewGameSettings(emptyList(), SkyjoGameMode.CLASSIC.settings)

        /** Ceux de la partie de [games] utilisée en dernier, tels qu'ils étaient à la fin ; null sans partie. */
        fun fromLast(games: List<SkyjoSavedGame>): SkyjoNewGameSettings? = last(games)
            ?.progress?.setup
            ?.let { SkyjoNewGameSettings(it.players, it.settings) }

        /** Partie utilisée en dernier. */
        fun last(games: List<SkyjoSavedGame>): SkyjoSavedGame? =
            games.maxWithOrNull(compareBy<SkyjoSavedGame> { it.lastActivityAt }.thenBy { it.createdAt })
    }
}
