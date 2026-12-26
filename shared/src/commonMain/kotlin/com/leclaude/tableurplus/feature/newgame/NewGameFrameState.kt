package com.leclaude.tableurplus.feature.newgame

import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlin.Boolean

/** Ce qui est commun aux jeux sur l'écran « Nouvelle partie ». [source] null : aucune partie de ce jeu. */
data class NewGameFrameState(
    val game: PlayableGame,
    val loading: Boolean,
    val source: SettingsSource?,
    val canStart: Boolean,
)
