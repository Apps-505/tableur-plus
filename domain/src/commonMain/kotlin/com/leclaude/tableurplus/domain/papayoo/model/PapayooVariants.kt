package com.leclaude.tableurplus.domain.papayoo.model

/**
 * Variantes retenues pour une partie. [NONE] correspond aux règles de base :
 * c'est ce qu'enregistre une partie créée avec l'interrupteur « Variantes » désactivé.
 */
data class PapayooVariants(
    /** Tous les Payoos et le Papayoo : 0 pour ce joueur, 250 pour chacun des autres. */
    val grandSlam: Boolean = false,
    /** Le Payoo 1 garde sa valeur et donne en plus un bonus de −10 à qui le ramasse. */
    val payooOneBonus: Boolean = false,
    /** Paris facultatifs sur les points de la manche ; null si la variante est désactivée. */
    val bet: PapayooBetVariant? = null,
    /** Destinataire de l'écart qui change à chaque manche ; null : toujours à gauche. */
    val passRotation: PapayooPassRotation? = null,
    /** Tomber pile sur la cible divise le score par deux (arrondi inférieur). */
    val exactScore: Boolean = false,
    /** Rendre le Papayoo à qui l'a donné lui coûte des points de plus ; null si la variante est désactivée. */
    val revenge: PapayooRevengeVariant? = null,
) {
    companion object {
        val NONE = PapayooVariants()
    }
}

/** Réglage de la variante Vengeance : [points] de plus par Papayoo rendu. */
data class PapayooRevengeVariant(val points: Int = DEFAULT_POINTS) {
    init {
        require(points in POINTS) { "Points de vengeance impossibles : $points" }
    }

    companion object {
        const val DEFAULT_POINTS = 20
        val POINTS = 1..250
    }
}

/** Réglage de la variante Pari : pénalité appliquée quand l'annonce est ratée. */
data class PapayooBetVariant(val missPenalty: PapayooBetPenalty)

/** Pénalité d'un pari raté. */
sealed interface PapayooBetPenalty {
    /** Points de pénalité pour une annonce de [announced] points. */
    fun pointsFor(announced: Int): Int

    /** Pénalité égale à l'annonce. */
    data object EqualToBet : PapayooBetPenalty {
        override fun pointsFor(announced: Int): Int = announced
    }

    /** Pénalité fixe, configurable en début de partie. */
    data class Fixed(val points: Int = DEFAULT_POINTS) : PapayooBetPenalty {
        init {
            require(points >= 0) { "La pénalité ne peut pas être négative : $points" }
        }

        override fun pointsFor(announced: Int): Int = points

        companion object {
            const val DEFAULT_POINTS = 20
        }
    }
}

/** Modes de rotation de l'écart. */
sealed interface PapayooPassRotation {
    /**
     * Gauche, puis droite, puis gauche… Jamais « en face ».
     * Avec [withNoPassRound], le cycle devient gauche, droite, manche sans écart.
     */
    data class LeftRight(val withNoPassRound: Boolean = false) : PapayooPassRotation

    /** Gauche, gauche +1, gauche +2… jusqu'au voisin de droite, puis une manche sans écart. */
    data object Progressive : PapayooPassRotation
}
