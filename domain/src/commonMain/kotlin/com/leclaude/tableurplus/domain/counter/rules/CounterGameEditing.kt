package com.leclaude.tableurplus.domain.counter.rules

import com.leclaude.tableurplus.domain.counter.model.CounterEnd

/** Fin de partie valable à partir de la manche [beforeRound]. */
data class CounterEndChange(val beforeRound: Int, val end: CounterEnd) {
    init {
        require(beforeRound >= 1) { "Les manches sont numérotées à partir de 1 : $beforeRound" }
    }
}

/**
 * Nouvelle fin d'une partie commencée, reprise ou copiée (docs/REGLES.md, « Compteur libre »).
 *
 * Elle vaut à partir de la prochaine manche. Un changement déjà prévu pour cette manche est remplacé : la nouvelle fin
 * se compare toujours à celle d'avant lui.
 */
object CounterGameEditing {

    /** Changement à enregistrer, ou null si [end] est déjà la fin de la partie. Refusé s'il ne reste rien à jouer. */
    fun change(game: CounterSavedGame, end: CounterEnd): CounterEndChange? {
        val base = game.copy(changes = game.changes.filter { it.beforeRound <= game.records.size }).progress
        require(base.canContinue(end)) { "Fin déjà atteinte : $end" }
        return CounterEndChange(game.records.size + 1, end).takeIf { end != base.setup.end }
    }
}
