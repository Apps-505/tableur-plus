package com.leclaude.tableurplus.feature.skyjo.newgame

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.series.SeriesChoice
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameLimits
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoNewGameSettings
import com.leclaude.tableurplus.feature.newgame.MissingChoice
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.feature.series.SeriesOptionUi
import com.leclaude.tableurplus.feature.setup.SeatedPlayer

/** Réglage ouvert dans un volet. */
enum class SkyjoNewGamePanel { PLAYERS, END, VARIANTS, SERIES }

/**
 * Réglages d'une partie de Skyjo en préparation.
 *
 * @property players joueurs dans l'ordre autour de la table.
 */
data class SkyjoNewGameForm(
    val players: List<PlayerId>,
    val settings: SkyjoGameSettings,
    val series: SeriesChoice = SeriesChoice(),
) {
    /** Partie à créer, ou null tant qu'il manque des joueurs. */
    val setup: SkyjoGameSetup? get() = if (players.size in
        SkyjoGameLimits.PLAYERS
    ) {
        SkyjoGameSetup(players, settings)
    } else {
        null
    }

    companion object {
        fun of(settings: SkyjoNewGameSettings) = SkyjoNewGameForm(settings.players, settings.settings)

        val BLANK = of(SkyjoNewGameSettings.BLANK)
    }
}

/**
 * État de l'écran « Nouvelle partie ».
 *
 * @property source choix affiché par le sélecteur ; null sans partie de ce jeu : le sélecteur est absent.
 * @property previous autre choix que « Réglages vierges » dans le sélecteur.
 * @property series séries de ce jeu, cochées ou non.
 * @property createdGameId partie créée : l'écran se ferme.
 */
data class SkyjoNewGameUiState(
    val loading: Boolean = true,
    val source: SettingsSource? = null,
    val previous: SettingsSource = SettingsSource.LAST_GAME,
    val form: SkyjoNewGameForm = SkyjoNewGameForm.BLANK,
    val seats: List<SeatedPlayer> = emptyList(),
    val available: List<Player> = emptyList(),
    val series: List<SeriesOptionUi> = emptyList(),
    val panel: SkyjoNewGamePanel? = null,
    val newPlayerDialog: Boolean = false,
    val nameError: NameError? = null,
    val creating: Boolean = false,
    val createdGameId: Long? = null,
) {
    val missing: MissingChoice? get() = if (form.setup == null) MissingChoice.PLAYERS else null

    val canStart: Boolean get() = !loading && form.setup != null && !creating && createdGameId == null
}
