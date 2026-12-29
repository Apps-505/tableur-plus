package com.leclaude.tableurplus.domain.skyjo.model

/**
 * Catalogue des variantes du Skyjo, dans l'ordre d'affichage : celles que l'appli compte, puis celles seulement
 * rappelées aux joueurs. L'ordre du calcul est dans le moteur.
 *
 * Tout `when` sur ce catalogue s'écrit sans `else` : une variante oubliée ne compile pas.
 */
enum class SkyjoVariant {
    CLOSING_BONUS,
    RESCUE,
    MILESTONES,
    SURVIVAL,
    RESCUE_KIT,
    IDENTICAL_ROW,
    STRAIGHT,
    GAMBLER,
    DOUBLE_DISCARD,
    ME_FIRST,
    ;

    private fun isActive(settings: SkyjoGameSettings): Boolean = when (this) {
        CLOSING_BONUS -> settings.variants.closingBonus
        RESCUE -> settings.rescueActive
        MILESTONES -> settings.variants.milestoneBonus != null
        SURVIVAL -> settings.survivalActive
        RESCUE_KIT -> settings.variants.rescueKit
        IDENTICAL_ROW -> settings.variants.identicalRow
        STRAIGHT -> settings.variants.straight
        GAMBLER -> settings.variants.gambler
        DOUBLE_DISCARD -> settings.variants.doubleDiscard
        ME_FIRST -> settings.variants.meFirst
    }

    companion object {
        /** Variantes qui ont un effet dans une partie jouée avec [settings]. */
        fun active(settings: SkyjoGameSettings): List<SkyjoVariant> = entries.filter { it.isActive(settings) }

        /** Celles qui ont un effet dans une manche à [playerCount] joueurs : « Moi d'abord » n'en a pas à deux. */
        fun inRound(settings: SkyjoGameSettings, playerCount: Int): List<SkyjoVariant> =
            active(settings).filter { it != ME_FIRST || playerCount > 2 }
    }
}
