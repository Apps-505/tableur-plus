package com.leclaude.tableurplus.domain.papayoo.model

/**
 * Catalogue des variantes du Papayoo, dans l'ordre d'affichage. L'ordre du calcul est dans le moteur.
 *
 * Tout `when` sur ce catalogue s'écrit sans `else` : une variante oubliée ne compile pas.
 */
enum class PapayooVariant {
    GRAND_SLAM,
    PAYOO_ONE,
    BET,
    ROTATION,
    EXACT_SCORE,
    REVENGE,
    ;

    private fun isActive(variants: PapayooVariants): Boolean = when (this) {
        GRAND_SLAM -> variants.grandSlam
        PAYOO_ONE -> variants.payooOneBonus
        BET -> variants.bet != null
        ROTATION -> variants.passRotation != null
        EXACT_SCORE -> variants.exactScore
        REVENGE -> variants.revenge != null
    }

    companion object {
        /** Variantes actives dans une partie jouée avec [variants]. */
        fun active(variants: PapayooVariants): List<PapayooVariant> = entries.filter { it.isActive(variants) }
    }
}
