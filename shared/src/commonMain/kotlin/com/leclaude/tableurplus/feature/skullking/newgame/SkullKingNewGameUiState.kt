package com.leclaude.tableurplus.feature.skullking.newgame

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.series.SeriesChoice
import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingDealRules
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingNewGameSettings
import com.leclaude.tableurplus.feature.newgame.MissingChoice
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.feature.series.SeriesOptionUi
import com.leclaude.tableurplus.feature.setup.SeatedPlayer

/** Réglage ouvert dans un volet. */
enum class SkullKingNewGamePanel { PLAYERS, DEALING, VARIANTS, SERIES }

/**
 * Réglages d'une partie de Skull King en préparation.
 *
 * @property players joueurs dans l'ordre autour de la table (sens des aiguilles d'une montre).
 * @property firstDealer joueur qui distribue la première manche ; à choisir à chaque partie.
 */
data class SkullKingNewGameForm(
    val players: List<PlayerId>,
    val variants: SkullKingVariants,
    val firstDealer: PlayerId? = null,
    val series: SeriesChoice = SeriesChoice(),
) {
    /** Variantes de la partie : sans le Butin à 2 joueurs, même s'il reste choisi ici. */
    val activeVariants: SkullKingVariants get() = variants.forPlayers(players.size)

    /** Partie à créer, ou null tant qu'il manque des joueurs ou le donneur. */
    val setup: SkullKingGameSetup?
        get() = firstDealer?.takeIf { hasEnoughPlayers }?.let {
            SkullKingGameSetup(players, firstDealer = it, variants = activeVariants)
        }

    val hasEnoughPlayers: Boolean get() = players.size in SkullKingGameLimits.PLAYERS

    companion object {
        fun of(settings: SkullKingNewGameSettings) = SkullKingNewGameForm(settings.players, settings.variants)

        val BLANK = of(SkullKingNewGameSettings.BLANK)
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
data class SkullKingNewGameUiState(
    val loading: Boolean = true,
    val source: SettingsSource? = null,
    val previous: SettingsSource = SettingsSource.LAST_GAME,
    val form: SkullKingNewGameForm = SkullKingNewGameForm.BLANK,
    val seats: List<SeatedPlayer> = emptyList(),
    val available: List<Player> = emptyList(),
    val series: List<SeriesOptionUi> = emptyList(),
    val panel: SkullKingNewGamePanel? = null,
    val newPlayerDialog: Boolean = false,
    val nameError: NameError? = null,
    val creating: Boolean = false,
    val createdGameId: Long? = null,
) {
    val dealer: Player? get() = seats.firstOrNull { it.isDealer }?.player

    /** Premier joueur de la première manche : le voisin de gauche du donneur. */
    val starter: Player?
        get() = form.setup?.let { setup ->
            val starter = SkullKingDealRules.starter(setup, round = 1)
            seats.firstOrNull { it.player.id == starter }?.player
        }

    val missing: MissingChoice?
        get() = when {
            !form.hasEnoughPlayers -> MissingChoice.PLAYERS
            form.firstDealer == null -> MissingChoice.DEALER
            else -> null
        }

    val canStart: Boolean get() = !loading && form.setup != null && !creating && createdGameId == null
}
