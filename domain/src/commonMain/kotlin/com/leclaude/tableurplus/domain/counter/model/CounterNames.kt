package com.leclaude.tableurplus.domain.counter.model

import com.leclaude.tableurplus.domain.model.PlayerNames

/** Noms des compteurs (docs/REGLES.md, « Compteur libre ») : ceux des joueurs pour le reste (`PlayerNames`). */
object CounterNames {
    /** Jeux qui avaient déjà leurs écrans quand les compteurs sont arrivés : aucun compteur n'a pu prendre leur nom. */
    private val NEVER_TAKEN = setOf("papayoo", "skyjo")

    /** Jeux ajoutés depuis : un compteur créé avant peut porter leur nom, et le garde. */
    private val ADDED_LATER = setOf("skull king")

    /** Vrai si un compteur ne peut plus prendre ce nom : il se confondrait avec un jeu qui a ses écrans. */
    fun isReserved(name: String): Boolean = PlayerNames.key(name) in NEVER_TAKEN + ADDED_LATER

    /** Vrai si un compteur d'une sauvegarde peut porter ce nom. */
    fun canExist(name: String): Boolean = PlayerNames.key(name) !in NEVER_TAKEN
}
