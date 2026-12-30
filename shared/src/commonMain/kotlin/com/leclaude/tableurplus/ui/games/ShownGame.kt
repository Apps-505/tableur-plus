package com.leclaude.tableurplus.ui.games

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.model.PlayedGame

/**
 * Jeu tel qu'une partie le montre : son nom, son icône, ses statistiques. Pour un jeu qui a ses écrans, c'est
 * [PlayableGame] ; un jeu qui en réunit plusieurs aura ici un cas pour chacun (docs/adr/0016-jeu-affiche.md).
 */
sealed interface ShownGame {
    /** Écrans qui jouent ce jeu. */
    val playable: PlayableGame

    /** Jeu dont il montre les parties, les séries et le classement. */
    val played: PlayedGame

    /** Valeur unique et stable : adresse d'un écran, état gardé après une rotation. */
    val key: String

    @Composable
    fun title(): String
}
