package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.DealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.VariantChoice
import com.leclaude.tableurplus.domain.papayoo.model.Variants

/**
 * Réglages proposés à « Nouvelle partie ». Le premier donneur n'en fait pas partie : il se choisit à chaque partie.
 *
 * @property players joueurs dans l'ordre autour de la table.
 */
data class NewGameSettings(
    val players: List<PlayerId>,
    val target: Int,
    val variants: VariantChoice,
    val dealerRotation: DealerRotation,
) {
    companion object {
        const val DEFAULT_TARGET = 350

        /** Réglages vierges : tout est à choisir. */
        val BLANK = NewGameSettings(emptyList(), DEFAULT_TARGET, VariantChoice.DEFAULT, DealerRotation.CLOCKWISE)

        /**
         * Réglages de la partie de [games] utilisée en dernier, tels qu'ils étaient à la fin ; null sans partie.
         * Si elle n'avait aucune variante, celles de la partie précédente qui en avait sont gardées en réserve,
         * pour les retrouver en réactivant les variantes.
         */
        fun fromLast(games: List<SavedGame>): NewGameSettings? {
            val recent = games.sortedWith(
                compareByDescending<SavedGame> { it.lastActivityAt }.thenByDescending { it.createdAt },
            )
            val last = recent.firstOrNull() ?: return null
            val setup = last.progress.setup
            return NewGameSettings(
                players = setup.players,
                target = last.target,
                variants = VariantChoice(
                    enabled = setup.variants != Variants.NONE,
                    variants = recent.map { it.progress.setup.variants }.firstOrNull { it != Variants.NONE }
                        ?: Variants.NONE,
                ),
                dealerRotation = setup.dealerRotation,
            )
        }
    }
}
