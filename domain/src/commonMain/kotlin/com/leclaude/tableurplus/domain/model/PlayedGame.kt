package com.leclaude.tableurplus.domain.model

/**
 * Jeu auquel appartiennent des parties qu'on peut comparer : séries, classement, statistiques et succès ne mélangent
 * jamais deux [PlayedGame] différents.
 *
 * @property counter compteur, pour un [type] qui en réunit plusieurs ; null pour les autres jeux.
 */
data class PlayedGame(val type: GameType, val counter: Long? = null)
