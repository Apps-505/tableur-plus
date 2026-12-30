package com.leclaude.tableurplus.feature.counter.round

import com.leclaude.tableurplus.domain.counter.model.CounterLimits
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.ui.components.NumberStepperRules

/** Lecture d'une saisie : [scores], texte de la case de chaque joueur. */
object CounterRoundEntryLogic : NumberStepperRules {
    private const val MAX_DIGITS = 4
    private const val MINUS = "-"

    /**
     * Garde le signe moins de tête et quatre chiffres au plus : aucun score tapé n'est hors limites. Case qui n'avait
     * que ce signe ([before]) : un chiffre tapé devant lui, curseur à gauche, ne le fait pas disparaître.
     */
    override fun clean(text: String, before: String): String {
        val trimmed = text.trim()
        val leading = trimmed.startsWith('-') || trimmed.startsWith('−')
        val sign = if (leading || (before == MINUS && MINUS in trimmed)) MINUS else ""
        return sign + trimmed.filter { it in '0'..'9' }.take(MAX_DIGITS)
    }

    /**
     * Touches « − » et « + » : change le score de 1, dans les limites possibles. Dans une case sans nombre, « − »
     * écrit le signe moins, absent du clavier numérique de certains téléphones.
     */
    override fun step(text: String, direction: Int): String {
        val current = text.toIntOrNull()
        return if (current == null && direction < 0) {
            MINUS
        } else {
            ((current ?: 0) + direction).coerceIn(CounterLimits.ROUND_SCORE).toString()
        }
    }

    /** Scores lisibles ; une case vide ou réduite au signe moins n'y figure pas. */
    fun read(scores: Map<PlayerId, String>): Map<PlayerId, Int> =
        scores.mapNotNull { (player, text) -> text.toIntOrNull()?.let { player to it } }.toMap()

    fun texts(scores: Map<PlayerId, Int>): Map<PlayerId, String> = scores.mapValues { it.value.toString() }
}
