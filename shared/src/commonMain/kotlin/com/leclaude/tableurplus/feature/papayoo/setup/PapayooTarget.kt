package com.leclaude.tableurplus.feature.papayoo.setup

/** Score cible d'une partie de Papayoo : valeurs proposées et limites de la saisie. */
object PapayooTarget {
    const val MAX = 9_999
    const val MAX_DIGITS = 4
    val PRESETS = listOf(250, 350, 500)

    /** Cible saisie à la main, ou null si elle n'est pas un nombre de [minimum] à [MAX]. */
    fun parse(text: String, minimum: Int = 1): Int? = text.trim().toIntOrNull()?.takeIf { it in minimum..MAX }
}
