package com.leclaude.tableurplus.domain.counter.model

import com.leclaude.tableurplus.domain.model.ScoreOrder

/**
 * Un compteur créé par l'utilisateur, pour un jeu qui n'a pas ses propres écrans.
 *
 * @property icon identifiant d'une icône de l'application.
 * @property order qui gagne ; ne change plus dès qu'une partie l'utilise.
 * @property end fin proposée à chaque nouvelle partie.
 */
data class Counter(val id: Long, val name: String, val icon: String, val order: ScoreOrder, val end: CounterEnd)
