package com.leclaude.tableurplus.feature.skyjo.game

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEditing
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import kotlinx.coroutines.flow.map
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.collections.List

enum class SkyjoEndAction { RESUME, DUPLICATE }

/**
 * Fin de partie à repousser avant de reprendre ou de dupliquer une partie dont une règle de fin est remplie.
 *
 * @property end fin de partie actuelle.
 * @property limits limites proposées, null si la limite actuelle convient.
 * @property rounds nombres de manches proposés, null si le nombre actuel convient.
 */
data class SkyjoEndRequest(
    val gameId: Long,
    val action: SkyjoEndAction,
    val end: SkyjoGameEnd,
    val limits: SkyjoStepChoices?,
    val rounds: SkyjoStepChoices?,
) {
    /** Fin de partie choisie ; null tant qu'une valeur nécessaire manque. */
    fun newEnd(limit: Int?, maxRounds: Int?): SkyjoGameEnd? {
        val missing = (limits != null && limit == null) || (rounds != null && maxRounds == null)
        return when {
            missing -> null
            end is SkyjoGameEnd.PointLimit -> SkyjoGameEnd.PointLimit(limit ?: end.limit, maxRounds ?: end.maxRounds)
            else -> maxRounds?.let { SkyjoGameEnd.RoundCount(it) }
        }
    }

    companion object {
        private val LIMIT_STEPS = listOf(50, 100, 150)
        private val ROUND_STEPS = listOf(1, 3, 5)

        /** Choix à demander pour rouvrir [game], ou null si elle peut continuer telle quelle. */
        fun of(game: SkyjoSavedGame, action: SkyjoEndAction): SkyjoEndRequest? {
            val end = game.progress.setup.settings.end
            val played = game.records.size
            val pointLimit = end as? SkyjoGameEnd.PointLimit
            val minimumLimit = pointLimit?.let {
                SkyjoGameEditing.minimumLimit(SkyjoGameEditing.withEnd(game, end), game).takeIf { minimum ->
                    minimum > it.limit
                }
            }
            val roundsReached = end.maxRounds?.let { it <= played } == true
            return SkyjoEndRequest(
                gameId = game.id,
                action = action,
                end = end,
                limits = minimumLimit?.let { SkyjoStepChoices(pointLimit.limit, LIMIT_STEPS, it) },
                rounds = if (roundsReached) SkyjoStepChoices(played, ROUND_STEPS, played + 1) else null,
            ).takeIf { it.limits != null || it.rounds != null }
        }
    }
}

/** Valeurs proposées : [current] augmentée de chaque pas ; les valeurs sous [minimum] ne sont pas acceptées. */
data class SkyjoStepChoices(val current: Int, val steps: List<Int>, val minimum: Int) {
    data class Choice(val value: Int, val step: Int, val valid: Boolean)

    val choices: List<Choice> get() = steps.map { Choice(current + it, it, current + it >= minimum) }

    /** Première valeur acceptée, choisie d'avance ; null s'il faut en taper une. */
    val default: Int? get() = choices.firstOrNull { it.valid }?.value
}
