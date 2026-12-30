package com.leclaude.tableurplus.feature.counter.newgame

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterLimits
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.series.SeriesChoice
import com.leclaude.tableurplus.feature.newgame.MissingChoice
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.feature.series.SeriesOptionUi
import com.leclaude.tableurplus.feature.setup.SeatedPlayer

/** Réglage ouvert dans un volet. */
enum class CounterNewGamePanel { PLAYERS, END, SERIES }

/**
 * Partie d'un compteur en préparation.
 *
 * @property players joueurs dans l'ordre autour de la table.
 * @property end fin choisie pour cette partie ; null : celle que le compteur propose, même s'il change entre-temps.
 */
data class CounterNewGameForm(
    val players: List<PlayerId> = emptyList(),
    val end: CounterEnd? = null,
    val series: SeriesChoice = SeriesChoice(),
) {
    val hasEnoughPlayers: Boolean get() = players.size in CounterLimits.PLAYERS
}

/**
 * État de l'écran « Nouvelle partie » d'un compteur.
 *
 * @property counters tous les compteurs, du dernier utilisé au plus ancien.
 * @property counter compteur choisi ; null s'il n'en existe aucun.
 * @property source choix affiché par le sélecteur ; null sans partie de ce compteur : le sélecteur est absent.
 * @property previous autre choix que « Réglages vierges » dans le sélecteur.
 * @property end fin de la partie, choisie ou proposée par le compteur ; null sans compteur.
 * @property series séries de ce compteur, cochées ou non.
 * @property createdGameId partie créée : l'écran se ferme.
 */
data class CounterNewGameUiState(
    val loading: Boolean = true,
    val counters: List<Counter> = emptyList(),
    val counter: Counter? = null,
    val source: SettingsSource? = null,
    val previous: SettingsSource = SettingsSource.LAST_GAME,
    val form: CounterNewGameForm = CounterNewGameForm(),
    val end: CounterEnd? = null,
    val seats: List<SeatedPlayer> = emptyList(),
    val available: List<Player> = emptyList(),
    val series: List<SeriesOptionUi> = emptyList(),
    val panel: CounterNewGamePanel? = null,
    val newPlayerDialog: Boolean = false,
    val nameError: NameError? = null,
    val creating: Boolean = false,
    val createdGameId: Long? = null,
) {
    val missing: MissingChoice?
        get() = when {
            counter == null -> MissingChoice.COUNTER
            !form.hasEnoughPlayers -> MissingChoice.PLAYERS
            else -> null
        }

    val canStart: Boolean get() = !loading && missing == null && !creating && createdGameId == null
}
