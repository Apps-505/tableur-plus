package com.leclaude.tableurplus.feature.newgame

import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlin.Boolean

/** Ce qui empêche de commencer la partie : le bouton du bas le dit et ouvre le choix. */
enum class MissingChoice { COUNTER, PLAYERS, DEALER }

/**
 * Ce qui est commun aux jeux sur l'écran « Nouvelle partie ».
 *
 * @property source null : aucune partie de ce jeu.
 * @property previous autre choix que « Réglages vierges ».
 * @property missing null : rien ne manque.
 */
data class NewGameFrameState(
    val game: PlayableGame,
    val loading: Boolean,
    val source: SettingsSource?,
    val previous: SettingsSource,
    val missing: MissingChoice?,
    val canStart: Boolean,
)
