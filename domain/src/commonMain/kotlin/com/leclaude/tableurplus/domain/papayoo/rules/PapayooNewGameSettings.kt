package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariantChoice
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants

/**
 * Réglages proposés à « Nouvelle partie ». Le premier donneur n'en fait pas partie : il se choisit à chaque partie.
 *
 * @property players joueurs dans l'ordre autour de la table.
 */
data class PapayooNewGameSettings(
    val players: List<PlayerId>,
    val target: Int,
    val variants: PapayooVariantChoice,
    val dealerRotation: PapayooDealerRotation,
) {
    companion object {
        const val DEFAULT_TARGET = 350

        /** Réglages vierges : tout est à choisir. */
        val BLANK =
            PapayooNewGameSettings(
                emptyList(),
                DEFAULT_TARGET,
                PapayooVariantChoice.DEFAULT,
                PapayooDealerRotation.CLOCKWISE,
            )

        private val lastFirst =
            compareByDescending<PapayooSavedGame> { it.lastActivityAt }.thenByDescending { it.createdAt }

        /** Partie utilisée en dernier. */
        fun last(games: List<PapayooSavedGame>): PapayooSavedGame? = games.minWithOrNull(lastFirst)

        /**
         * Réglages de la partie de [games] utilisée en dernier, tels qu'ils étaient à la fin ; null sans partie.
         * Si elle n'avait aucune variante, celles de la partie précédente qui en avait sont gardées en réserve,
         * pour les retrouver en réactivant les variantes.
         */
        fun fromLast(games: List<PapayooSavedGame>): PapayooNewGameSettings? {
            val recent = games.sortedWith(lastFirst)
            val last = recent.firstOrNull() ?: return null
            val setup = last.progress.setup
            return PapayooNewGameSettings(
                players = setup.players,
                target = last.target,
                variants = PapayooVariantChoice(
                    enabled = setup.variants != PapayooVariants.NONE,
                    variants = recent.map { it.progress.setup.variants }.firstOrNull { it != PapayooVariants.NONE }
                        ?: PapayooVariants.NONE,
                ),
                dealerRotation = setup.dealerRotation,
            )
        }
    }
}
