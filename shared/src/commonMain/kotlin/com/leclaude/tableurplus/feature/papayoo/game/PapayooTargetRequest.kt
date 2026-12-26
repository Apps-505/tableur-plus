package com.leclaude.tableurplus.feature.papayoo.game

import com.leclaude.tableurplus.feature.papayoo.setup.PapayooTarget

/** Choix de la nouvelle cible avant de reprendre ou de dupliquer une partie. */
data class PapayooTargetRequest(
    val gameId: Long,
    val action: PapayooTargetAction,
    val currentTarget: Int,
    val minimumTarget: Int,
)

enum class PapayooTargetAction { RESUME, DUPLICATE }

/**
 * Cibles proposées pour reprendre ou dupliquer : la cible actuelle si elle est encore valable,
 * puis l'actuelle +50, +100, +250. Une cible est valable si elle dépasse tous les scores.
 */
object PapayooTargetChoices {
    val STEPS = listOf(50, 100, 250)

    data class Choice(val target: Int, val step: Int, val valid: Boolean)

    fun of(request: PapayooTargetRequest): List<Choice> = (listOf(0) + STEPS).map { step ->
        val target = request.currentTarget + step
        Choice(target = target, step = step, valid = target >= request.minimumTarget)
    }

    /** Cible tapée, si c'est un nombre valable. */
    fun parse(text: String, request: PapayooTargetRequest): Int? =
        PapayooTarget.parse(text)?.takeIf { it >= request.minimumTarget }

    /** Première cible valable, sélectionnée par défaut. */
    fun default(request: PapayooTargetRequest): Int? = of(request).firstOrNull { it.valid }?.target
}
