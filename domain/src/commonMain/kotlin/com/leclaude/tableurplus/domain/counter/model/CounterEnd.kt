package com.leclaude.tableurplus.domain.counter.model

/** Ce qui termine une partie : une seule règle à la fois. */
sealed interface CounterEnd {

    /** Dès qu'un joueur atteint ou dépasse [score] : une cible ou une limite, selon le sens du compteur. */
    data class Target(val score: Int) : CounterEnd {
        init {
            require(score in CounterLimits.TARGET) { "Score de fin invalide : $score" }
        }
    }

    data class RoundCount(val rounds: Int) : CounterEnd {
        init {
            require(rounds in CounterLimits.ROUNDS) { "Nombre de manches invalide : $rounds" }
        }
    }

    /** Seulement quand les joueurs le décident. */
    data object Manual : CounterEnd
}
