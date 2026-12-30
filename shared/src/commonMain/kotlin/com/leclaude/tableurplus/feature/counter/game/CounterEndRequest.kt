package com.leclaude.tableurplus.feature.counter.game

import androidx.compose.foundation.layout.size
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterLimits
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.feature.counter.setup.CounterEndChoices
import kotlinx.coroutines.flow.map
import kotlin.collections.List

enum class CounterEndAction { RESUME, DUPLICATE }

/**
 * Fin à remplacer avant de reprendre ou de dupliquer une partie dont la fin est atteinte.
 *
 * @property order sens du compteur : le score de fin est une cible ou une limite.
 * @property minimum plus petite valeur qui laisse jouer une manche : score de fin, ou nombre de manches.
 * @property choices fins proposées, du même genre que l'ancienne puis à la main ; la première est choisie d'avance.
 */
data class CounterEndRequest(
    val action: CounterEndAction,
    val order: ScoreOrder,
    val end: CounterEnd,
    val played: Int,
    val minimum: Int,
    val choices: List<Choice>,
) {
    /** [step] : ce qui s'ajoute à l'ancien score de fin, ou aux manches jouées. */
    data class Choice(val end: CounterEnd, val step: Int = 0)

    /** Fin tapée au clavier ; null si elle est illisible ou ne laisse aucune manche à jouer. */
    fun parse(text: String): CounterEnd? = when (end) {
        is CounterEnd.Target -> CounterEndChoices.parseTarget(text)?.takeIf { it >= minimum }?.let(CounterEnd::Target)

        is CounterEnd.RoundCount ->
            CounterEndChoices.parseRounds(text)?.takeIf { it >= minimum }?.let(CounterEnd::RoundCount)

        CounterEnd.Manual -> null
    }

    companion object {
        private val ROUND_STEPS = listOf(1, 3, 5)

        /** Un dixième, un quart et la moitié du score de fin : les valeurs suivent l'échelle du jeu. */
        private val TARGET_DIVISORS = listOf(10, 4, 2)

        /** Choix à demander pour rouvrir [game], ou null si elle peut continuer telle quelle. */
        fun of(game: CounterSavedGame, action: CounterEndAction): CounterEndRequest? {
            val progress = game.progress
            val end = progress.setup.end
            val minimum = CounterEndChoices.minimum(end, progress) ?: return null
            val choices = when (end) {
                is CounterEnd.Target -> TARGET_DIVISORS.map { (end.score / it).coerceAtLeast(1) }.distinct()
                    .filter { end.score + it in minimum..CounterLimits.TARGET.last }
                    .map { Choice(CounterEnd.Target(end.score + it), it) }

                is CounterEnd.RoundCount ->
                    ROUND_STEPS
                        .filter { progress.rounds.size + it in minimum..CounterLimits.ROUNDS.last }
                        .map { Choice(CounterEnd.RoundCount(progress.rounds.size + it), it) }

                CounterEnd.Manual -> emptyList()
            }
            return CounterEndRequest(
                action = action,
                order = progress.setup.order,
                end = end,
                played = progress.rounds.size,
                minimum = minimum,
                choices = choices + Choice(CounterEnd.Manual),
            )
        }
    }
}
