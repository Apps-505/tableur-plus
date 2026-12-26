package com.leclaude.tableurplus.feature.skyjo.newgame

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameLimits
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.rules.GameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoNewGameSettings
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import kotlin.Boolean
import kotlin.Long
import kotlin.collections.List

/** Réglage ouvert dans un volet. */
enum class NewGamePanel { PLAYERS, END, VARIANTS }

/**
 * Réglages d'une partie de Skyjo en préparation.
 *
 * @property players joueurs dans l'ordre autour de la table.
 */
data class NewGameForm(val players: List<PlayerId>, val settings: SkyjoGameSettings) {
    /** Partie à créer, ou null tant qu'il manque des joueurs. */
    val setup: GameSetup? get() = if (players.size in SkyjoGameLimits.PLAYERS) GameSetup(players, settings) else null

    companion object {
        fun of(settings: SkyjoNewGameSettings) = NewGameForm(settings.players, settings.settings)

        val BLANK = of(SkyjoNewGameSettings.BLANK)
    }
}

/**
 * État de l'écran « Nouvelle partie ».
 *
 * @property source choix affiché par le sélecteur ; null sans partie de ce jeu : le sélecteur est absent.
 * @property createdGameId partie créée : l'écran se ferme.
 */
data class SkyjoNewGameUiState(
    val loading: Boolean = true,
    val source: SettingsSource? = null,
    val form: NewGameForm = NewGameForm.BLANK,
    val seats: List<SeatedPlayer> = emptyList(),
    val available: List<Player> = emptyList(),
    val panel: NewGamePanel? = null,
    val newPlayerDialog: Boolean = false,
    val nameError: NameError? = null,
    val creating: Boolean = false,
    val createdGameId: Long? = null,
) {
    val canStart: Boolean get() = !loading && form.setup != null && !creating && createdGameId == null
}
