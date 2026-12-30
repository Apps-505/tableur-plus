package com.leclaude.tableurplus.feature.counter.round

import com.leclaude.tableurplus.domain.counter.model.CounterLimits
import com.leclaude.tableurplus.domain.model.PlayerId

/** Lecture d'une saisie : [scores], texte de la case de chaque joueur. */
object CounterRoundEntryLogic {
    private const val MAX_DIGITS = 4
    private const val MINUS = "-"

    /** Garde le signe moins de tête et quatre chiffres au plus : aucun score tapé n'est hors limites. */
    fun clean(text: String): String {
        val trimmed = text.trim()
        val sign = if (trimmed.startsWith('-') || trimmed.startsWith('−')) MINUS else ""
        return sign + trimmed.filter { it in '0'..'9' }.take(MAX_DIGITS)
    }

    /**
     * Touches « − » et « + » : ajoute [delta] au score, dans les limites possibles. Dans une case sans nombre, « − »
     * écrit le signe moins, absent du clavier numérique de certains téléphones.
     */
    fun step(text: String, delta: Int): String {
        val current = text.toIntOrNull()
        return if (current == null && delta < 0) {
            MINUS
        } else {
            ((current ?: 0) + delta).coerceIn(CounterLimits.ROUND_SCORE).toString()
        }
    }

    /** Scores lisibles ; une case vide ou réduite au signe moins n'y figure pas. */
    fun read(scores: Map<PlayerId, String>): Map<PlayerId, Int> =
        scores.mapNotNull { (player, text) -> text.toIntOrNull()?.let { player to it } }.toMap()

    fun texts(scores: Map<PlayerId, Int>): Map<PlayerId, String> = scores.mapValues { it.value.toString() }
}
