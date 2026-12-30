package com.leclaude.tableurplus.feature.skullking.round

import com.leclaude.tableurplus.ui.components.NumberStepperRules

/** Case d'un nombre positif, de 0 à [max] par pas de [step] avec les touches ; au clavier, tout nombre court passe. */
data class SkullKingStepperRules(val max: Int, val step: Int = 1) : NumberStepperRules {

    /** Garde les chiffres, sans zéro inutile devant ; un nombre trop grand reste affiché, pour être signalé. */
    override fun clean(text: String, before: String): String {
        val digits = text.filter { it in '0'..'9' }
        return (if (digits.length > 1) digits.trimStart('0').ifEmpty { "0" } else digits).take(MAX_DIGITS)
    }

    /** Case vide : « − » écrit 0, « + » le premier pas. */
    override fun step(text: String, direction: Int): String {
        val current = text.toIntOrNull() ?: 0
        val next = if (direction > 0) (current / step + 1) * step else (current - 1).floorDiv(step) * step
        return next.coerceIn(0, max).toString()
    }

    private companion object {
        const val MAX_DIGITS = 3
    }
}
