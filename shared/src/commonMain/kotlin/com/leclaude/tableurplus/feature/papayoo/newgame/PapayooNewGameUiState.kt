package com.leclaude.tableurplus.feature.papayoo.newgame

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariantChoice
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDealRules
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooNewGameSettings
import com.leclaude.tableurplus.domain.series.SeriesChoice
import com.leclaude.tableurplus.feature.newgame.MissingChoice
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.feature.series.SeriesOptionUi
import com.leclaude.tableurplus.feature.setup.SeatedPlayer

/** Réglage ouvert dans un volet. */
enum class PapayooNewGamePanel { PLAYERS, DEALING, TARGET, VARIANTS, SERIES }

/**
 * Réglages d'une partie de Papayoo en préparation.
 *
 * @property players joueurs dans l'ordre autour de la table (sens des aiguilles d'une montre).
 * @property firstDealer joueur qui distribue la première manche ; à choisir à chaque partie.
 */
data class PapayooNewGameForm(
    val players: List<PlayerId>,
    val target: Int,
    val variants: PapayooVariantChoice,
    val rotation: PapayooDealerRotation,
    val firstDealer: PlayerId? = null,
    val series: SeriesChoice = SeriesChoice(),
) {
    /** Partie à créer, ou null tant qu'il manque des joueurs ou le donneur. */
    val setup: PapayooGameSetup?
        get() = firstDealer?.takeIf { PapayooDealRules.isValidPlayerCount(players.size) }?.let {
            PapayooGameSetup(players, variants.effective, firstDealer = it, dealerRotation = rotation)
        }

    companion object {
        fun of(settings: PapayooNewGameSettings) =
            PapayooNewGameForm(settings.players, settings.target, settings.variants, settings.dealerRotation)

        val BLANK = of(PapayooNewGameSettings.BLANK)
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
data class PapayooNewGameUiState(
    val loading: Boolean = true,
    val source: SettingsSource? = null,
    val previous: SettingsSource = SettingsSource.LAST_GAME,
    val form: PapayooNewGameForm = PapayooNewGameForm.BLANK,
    val seats: List<SeatedPlayer> = emptyList(),
    val available: List<Player> = emptyList(),
    val series: List<SeriesOptionUi> = emptyList(),
    val panel: PapayooNewGamePanel? = null,
    val newPlayerDialog: Boolean = false,
    val nameError: NameError? = null,
    val creating: Boolean = false,
    val createdGameId: Long? = null,
) {
    val dealer: Player? get() = seats.firstOrNull { it.isDealer }?.player

    val missing: MissingChoice?
        get() = when {
            !PapayooDealRules.isValidPlayerCount(form.players.size) -> MissingChoice.PLAYERS
            form.firstDealer == null -> MissingChoice.DEALER
            else -> null
        }

    val canStart: Boolean get() = !loading && form.setup != null && !creating && createdGameId == null
}
