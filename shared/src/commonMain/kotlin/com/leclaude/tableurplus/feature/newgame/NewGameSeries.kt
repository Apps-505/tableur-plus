package com.leclaude.tableurplus.feature.newgame

import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.series.SeriesChoice
import com.leclaude.tableurplus.feature.series.SeriesPicker

/**
 * Séries cochées au départ d'une partie de [game], parmi [all]. [nextOf] : série dont on joue la « Partie suivante »,
 * s'il y en a une.
 */
class NewGameSeries(private val all: List<Series>, game: PlayedGame, nextOf: Long?) {
    private val next: Series? = all.firstOrNull { it.id == nextOf && it.game == game }

    /** Réglages vierges : aucune série, sauf pour une « Partie suivante ». */
    val blank = SeriesChoice(existing = setOfNotNull(next?.id))

    /** Parties dont on peut reprendre les réglages : celles de la série, ou toutes. */
    fun canStartFrom(gameId: Long): Boolean = next == null || gameId in next.gameIds

    /** Dernière partie : ses séries, ou la seule série dont on joue la « Partie suivante ». */
    fun after(gameId: Long): SeriesChoice = if (next == null) SeriesPicker.current(all, gameId) else blank

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val SERIES_ID = "seriesId"

        /** Valeur de l'argument sans « Partie suivante ». */
        const val NO_SERIES = 0L
    }
}
