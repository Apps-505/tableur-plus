package com.leclaude.tableurplus.feature.newgame

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.DealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.VariantChoice
import com.leclaude.tableurplus.domain.papayoo.rules.DealRules
import com.leclaude.tableurplus.domain.papayoo.rules.GameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.NewGameSettings
import com.leclaude.tableurplus.feature.papayoo.setup.SeatedPlayer
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.ui.games.PlayableGame

/** Point de départ des réglages : ceux de la dernière partie du jeu, ou rien. */
enum class SettingsSource { LAST_GAME, BLANK }

/** Réglage ouvert dans un volet. */
enum class NewGamePanel { PLAYERS, DEALING, TARGET, VARIANTS }

/**
 * Réglages d'une partie de Papayoo en préparation.
 *
 * @property players joueurs dans l'ordre autour de la table (sens des aiguilles d'une montre).
 * @property firstDealer joueur qui distribue la première manche ; à choisir à chaque partie.
 */
data class NewGameForm(
    val players: List<PlayerId>,
    val target: Int,
    val variants: VariantChoice,
    val rotation: DealerRotation,
    val firstDealer: PlayerId? = null,
) {
    /** Partie à créer, ou null tant qu'il manque des joueurs ou le donneur. */
    val setup: GameSetup? get() = firstDealer?.takeIf { DealRules.isValidPlayerCount(players.size) }?.let {
        GameSetup(players, variants.effective, firstDealer = it, dealerRotation = rotation)
    }

    companion object {
        fun of(settings: NewGameSettings) =
            NewGameForm(settings.players, settings.target, settings.variants, settings.dealerRotation)

        val BLANK = of(NewGameSettings.BLANK)
    }
}

/**
 * État de l'écran « Nouvelle partie ».
 *
 * @property source choix affiché par le sélecteur ; null sans partie de ce jeu : le sélecteur est absent.
 * @property createdGameId partie créée : l'écran se ferme.
 */
data class NewGameUiState(
    val loading: Boolean = true,
    val game: PlayableGame = PlayableGame.PAPAYOO,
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
    val dealer: Player? get() = seats.firstOrNull { it.isDealer }?.player

    val canStart: Boolean get() = !loading && form.setup != null && !creating && createdGameId == null
}
