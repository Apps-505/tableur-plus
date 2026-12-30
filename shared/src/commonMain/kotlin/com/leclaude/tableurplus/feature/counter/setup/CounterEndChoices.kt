package com.leclaude.tableurplus.feature.counter.setup

import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterLimits

/** Fins de partie proposées, et lecture d'une valeur tapée. */
object CounterEndChoices {
    val TARGETS = listOf(100, 500, 1000)
    val ROUNDS = listOf(5, 10, 15)
    val DEFAULT_TARGET = CounterEnd.Target(1000)
    val DEFAULT_ROUNDS = CounterEnd.RoundCount(10)
    const val TARGET_DIGITS = 5
    const val ROUNDS_DIGITS = 2

    fun parseTarget(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in CounterLimits.TARGET }

    fun parseRounds(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in CounterLimits.ROUNDS }
}
