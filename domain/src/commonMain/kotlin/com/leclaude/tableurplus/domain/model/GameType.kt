package com.leclaude.tableurplus.domain.model

/**
 * Jeux dont l'application compte les points.
 *
 * @property code valeur enregistrée dans la base et dans les sauvegardes : ne change jamais.
 */
enum class GameType(val code: String) {
    PAPAYOO("papayoo"),
    SKYJO("skyjo"),

    /** Tous les compteurs créés par l'utilisateur ; chacun est un [PlayedGame] différent. */
    COUNTER("counter"),
    SKULL_KING("skull_king"),
    ;

    companion object {
        /** Null si le code est inconnu (jeu ajouté par une version plus récente). */
        fun fromCode(code: String): GameType? = entries.firstOrNull { it.code == code }
    }
}
