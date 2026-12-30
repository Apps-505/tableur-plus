package com.leclaude.tableurplus.domain.counter.model

import com.leclaude.tableurplus.domain.model.PlayerNames

/** Noms des compteurs (docs/REGLES.md, « Compteur libre ») : ceux des joueurs pour le reste (`PlayerNames`). */
object CounterNames {
    /** Clés des jeux qui ont leurs écrans : un compteur du même nom se confondrait avec eux. */
    private val RESERVED = setOf("papayoo", "skyjo")

    fun isReserved(name: String): Boolean = PlayerNames.key(name) in RESERVED
}
