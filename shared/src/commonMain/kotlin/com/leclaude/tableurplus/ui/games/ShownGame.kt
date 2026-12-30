package com.leclaude.tableurplus.ui.games

import androidx.compose.runtime.Composable

/**
 * Jeu tel qu'une partie le montre : son nom, son icône, ses statistiques. Pour un jeu qui a ses écrans, c'est
 * [PlayableGame] ; un jeu qui en réunit plusieurs aura ici un cas pour chacun (docs/adr/0016-jeu-affiche.md).
 */
sealed interface ShownGame {
    /** Écrans qui jouent ce jeu. */
    val playable: PlayableGame

    /** Valeur unique et stable : adresse d'un écran, état gardé après une rotation. */
    val key: String

    @Composable
    fun title(): String
}
