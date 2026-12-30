package com.leclaude.tableurplus.domain.skullking.model

/** Variantes d'une partie, fixées à sa création ; toutes désactivées au départ. */
data class SkullKingVariants(
    val keptBonus: Boolean = false,
    val kraken: Boolean = false,
    val whiteWhale: Boolean = false,
    val loot: Boolean = false,
) {
    /** Les mêmes, sans celles qui n'existent pas à [playerCount] joueurs. */
    fun forPlayers(playerCount: Int): SkullKingVariants =
        if (SkullKingVariant.LOOT.isOffered(playerCount)) this else copy(loot = false)
}

/**
 * Catalogue des variantes du Skull King, dans l'ordre d'affichage.
 *
 * Tout `when` sur ce catalogue s'écrit sans `else` : une variante oubliée ne compile pas.
 */
enum class SkullKingVariant {
    /** Les bonus s'ajoutent aussi à une mise ratée. */
    KEPT_BONUS,

    /** Un pli peut être détruit. */
    KRAKEN,

    /** Un pli peut être défaussé. */
    WHITE_WHALE,

    /** Un bonus pour deux alliés qui réussissent leur mise. */
    LOOT,
    ;

    /** Vrai si un pli peut n'être remporté par personne. */
    val losesTrick: Boolean
        get() = when (this) {
            KRAKEN, WHITE_WHALE -> true
            KEPT_BONUS, LOOT -> false
        }

    private fun isActive(variants: SkullKingVariants): Boolean = when (this) {
        KEPT_BONUS -> variants.keptBonus
        KRAKEN -> variants.kraken
        WHITE_WHALE -> variants.whiteWhale
        LOOT -> variants.loot
    }

    /** Vrai si la variante peut être choisie : les cartes Butin sont retirées à 2 joueurs. */
    fun isOffered(playerCount: Int): Boolean = when (this) {
        KEPT_BONUS, KRAKEN, WHITE_WHALE -> true
        LOOT -> playerCount > 2
    }

    companion object {
        fun active(variants: SkullKingVariants): List<SkullKingVariant> = entries.filter { it.isActive(variants) }
    }
}
