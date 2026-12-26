package com.leclaude.tableurplus.feature.skyjo.setup

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameLimits
import kotlin.Int
import kotlin.String

/** Fins de partie proposées, et lecture d'une valeur tapée. */
object SkyjoEndChoices {
    val LIMITS = listOf(100, 150, 200)
    val ROUNDS = listOf(SkyjoGameLimits.DEFAULT_ROUND_COUNT, 10, 15)
    val MAX_ROUNDS = listOf(10, 15, 20)
    const val DEFAULT_MAX_ROUNDS = 15
    private const val HIGHEST_LIMIT = 9_990
    private const val HIGHEST_ROUNDS = 99

    /** Limite de points saisie : un multiple de 10 jusqu'à 9990, sinon null. */
    fun parseLimit(text: String): Int? =
        text.trim().toIntOrNull()?.takeIf { it <= HIGHEST_LIMIT && SkyjoGameLimits.isValidPointLimit(it) }

    /** Nombre de manches saisi, de 1 à 99, sinon null. */
    fun parseRounds(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..HIGHEST_ROUNDS }
}
