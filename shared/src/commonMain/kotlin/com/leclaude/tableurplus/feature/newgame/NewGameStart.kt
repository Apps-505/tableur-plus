package com.leclaude.tableurplus.feature.newgame

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.ui.games.PlayableGame

/** Partie terminée d'où vient « Nouvelle partie » : ses réglages remplacent ceux de la dernière partie du jeu. */
class NewGameStart(savedStateHandle: SavedStateHandle) {
    val game: PlayableGame? = PlayableGame.entries.firstOrNull { it.name == savedStateHandle.get<String>(GAME) }

    private val gameId: Long? = savedStateHandle[GAME_ID]

    /** Point de départ proposé d'abord pour [game]. */
    fun sourceFor(game: PlayableGame): SettingsSource =
        if (game == this.game) SettingsSource.SAME_GAME else SettingsSource.LAST_GAME

    /** Vrai si les réglages de la partie [id] de [game] peuvent être repris. */
    fun accepts(game: PlayableGame, id: Long): Boolean = game != this.game || id == gameId

    companion object {
        /** Noms des arguments de navigation (propriétés de la destination). */
        const val GAME = "game"
        const val GAME_ID = "gameId"

        /** Valeur de l'argument sans partie de départ. */
        const val NO_GAME = ""
    }
}
