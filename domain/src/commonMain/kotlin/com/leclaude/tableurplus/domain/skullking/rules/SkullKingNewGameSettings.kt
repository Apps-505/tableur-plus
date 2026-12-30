package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants

/**
 * Réglages proposés à « Nouvelle partie ». Le premier donneur n'en fait pas partie : il se choisit à chaque partie.
 *
 * @property players joueurs dans l'ordre autour de la table.
 */
data class SkullKingNewGameSettings(val players: List<PlayerId>, val variants: SkullKingVariants) {
    companion object {
        /** Réglages vierges : aucun joueur, aucune variante. */
        val BLANK = SkullKingNewGameSettings(emptyList(), SkullKingVariants())

        /** Ceux de la partie de [games] utilisée en dernier ; null sans partie. */
        fun fromLast(games: List<SkullKingSavedGame>): SkullKingNewGameSettings? =
            last(games)?.setup?.let { SkullKingNewGameSettings(it.players, it.variants) }

        /** Partie utilisée en dernier. */
        fun last(games: List<SkullKingSavedGame>): SkullKingSavedGame? =
            games.maxWithOrNull(compareBy<SkullKingSavedGame> { it.lastActivityAt }.thenBy { it.createdAt })
    }
}
