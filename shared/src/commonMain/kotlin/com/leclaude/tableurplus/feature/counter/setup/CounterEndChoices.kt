package com.leclaude.tableurplus.feature.counter.setup

import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterLimits
import com.leclaude.tableurplus.domain.counter.rules.CounterGameProgress

/** Fins de partie proposées, et lecture d'une valeur tapée. */
object CounterEndChoices {
    val TARGETS = listOf(100, 500, 1000)
    val ROUNDS = listOf(5, 10, 15)
    val DEFAULT_TARGET = CounterEnd.Target(1000)
    val DEFAULT_ROUNDS = CounterEnd.RoundCount(10)
    const val TARGET_DIGITS = 5
    const val ROUNDS_DIGITS = 2

    /**
     * Plus petite valeur de [end] qui laisse une manche à jouer après [progress] : score de fin, ou nombre de manches.
     * Null si [end] convient déjà.
     */
    fun minimum(end: CounterEnd, progress: CounterGameProgress): Int? = when {
        progress.canContinue(end) -> null
        end is CounterEnd.RoundCount -> progress.rounds.size + 1
        else -> progress.totals.values.max() + 1
    }

    fun parseTarget(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in CounterLimits.TARGET }

    fun parseRounds(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in CounterLimits.ROUNDS }
}
