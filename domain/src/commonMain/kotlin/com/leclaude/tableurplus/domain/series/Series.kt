package com.leclaude.tableurplus.domain.series

import com.leclaude.tableurplus.domain.model.PlayedGame

/**
 * Série : plusieurs parties d'un même jeu dont les scores se cumulent (docs/REGLES.md, « Séries »). Une partie peut
 * être dans plusieurs séries. Le nom suit les règles des noms de joueurs (`PlayerNames`), unique pour chaque jeu.
 */
data class Series(val id: Long, val game: PlayedGame, val name: String, val gameIds: Set<Long>)

/** Séries choisies pour une partie : [existing] par leur identifiant, [created] par leur nom, à créer avec elle. */
data class SeriesChoice(val existing: Set<Long> = emptySet(), val created: List<String> = emptyList()) {
    val isEmpty: Boolean get() = existing.isEmpty() && created.isEmpty()
}
