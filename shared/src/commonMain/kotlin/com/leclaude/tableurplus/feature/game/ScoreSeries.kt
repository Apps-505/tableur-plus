package com.leclaude.tableurplus.feature.game

import kotlin.Int
import kotlin.String
import kotlin.collections.List

/**
 * Courbe d'un joueur.
 *
 * @property points score avant la première manche (index 0) puis après chaque manche ; null quand le joueur
 *   n'est pas dans la partie. Un joueur qui arrive démarre à son score d'arrivée, juste avant sa première manche.
 * @property rounds résultat de chaque manche, null pour une manche qu'il n'a pas jouée.
 */
data class ScoreSeries(val name: String, val colorIndex: Int, val points: List<Int?>, val rounds: List<Int?>)
