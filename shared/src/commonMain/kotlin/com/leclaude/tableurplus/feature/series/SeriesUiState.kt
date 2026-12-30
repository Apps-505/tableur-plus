package com.leclaude.tableurplus.feature.series

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.series.SeriesGame
import com.leclaude.tableurplus.domain.series.SeriesStanding
import com.leclaude.tableurplus.domain.series.SeriesStandings
import com.leclaude.tableurplus.feature.gamelist.GameListItem
import com.leclaude.tableurplus.feature.gamelist.GameRowUi
import com.leclaude.tableurplus.feature.gamelist.GameSummary
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownGame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Score d'un joueur dans une partie de la série. */
data class SeriesCellUi(val score: Int, val winner: Boolean)

/**
 * Joueur du tableau.
 *
 * @property place rang ; null pour un joueur absent d'une partie.
 * @property cells un score par colonne ; vide pour un joueur absent d'une partie.
 */
data class SeriesRowUi(
    val name: String,
    val colorIndex: Int,
    val place: Int?,
    val total: Int,
    val average: Double?,
    val gamesPlayed: Int,
    val cells: List<SeriesCellUi>,
)

/**
 * Cumul de la série.
 *
 * @property columns numéros des parties terminées, les seules qui comptent.
 * @property running une partie est en cours : elle comptera plus tard.
 */
data class SeriesTableUi(
    val columns: List<Int>,
    val ranking: List<SeriesRowUi>,
    val absent: List<SeriesRowUi>,
    val running: Boolean,
)

/** Partie de la série, avec son numéro. */
data class SeriesGameUi(val number: Int, val row: GameRowUi)

/** [games] : de la dernière à la première ; [others] : parties du même jeu qui n'y sont pas. */
data class SeriesUi(
    val id: Long,
    val name: String,
    val game: ShownGame,
    val table: SeriesTableUi,
    val games: List<SeriesGameUi>,
    val others: List<GameListItem>,
)

/**
 * État de l'écran d'une série.
 *
 * @property series null pendant le chargement, ou si la série n'existe plus.
 * @property picked parties cochées dans « Ajouter des parties » ; null : volet fermé.
 */
data class SeriesUiState(
    val loading: Boolean = true,
    val now: Long = 0,
    val series: SeriesUi? = null,
    val picked: Set<Long>? = null,
    val renaming: Boolean = false,
    val nameError: NameError? = null,
) {
    val closed: Boolean get() = !loading && series == null
}

object SeriesUiMapper {
    /** [games] : toutes les parties, de la dernière utilisée à la plus ancienne. */
    fun map(series: Series, games: List<GameSummary>, players: List<Player>): SeriesUi {
        val names = players.associate { it.id to it.name }
        val inSeries = SeriesPlaces.ordered(series, games)
        // Toujours au moins une partie dans une série : elle connaît le nom et l'icône du compteur.
        val game = inSeries.firstOrNull()?.game ?: PlayableGame.of(series.game.type)
        return SeriesUi(
            id = series.id,
            name = series.name,
            game = game,
            table = table(inSeries, names),
            games = inSeries.mapIndexed { index, one -> SeriesGameUi(index + 1, GameRowUi.of(one, names)) }.reversed(),
            others = games.filter { it.game.played == series.game && it.id !in series.gameIds }.map {
                it.toListItem(names)
            },
        )
    }

    fun standings(games: List<GameSummary>): SeriesStandings = SeriesStandings.of(games.map(::seriesGame))

    private fun seriesGame(game: GameSummary) = SeriesGame(
        id = game.id,
        finished = game.finished,
        scores = game.ranking.associate { it.player to it.total },
        winners = game.winners.toSet(),
        order = game.scoreOrder,
    )

    private fun table(games: List<GameSummary>, names: Map<PlayerId, String>): SeriesTableUi {
        val standings = standings(games)
        val everyone = games.flatMap { it.everyone }.distinct()
        val finished = games.map(::seriesGame).filter { it.finished }

        fun row(standing: SeriesStanding, cells: List<SeriesCellUi>) = SeriesRowUi(
            name = names[standing.player].orEmpty(),
            colorIndex = everyone.indexOf(standing.player),
            place = standing.place,
            total = standing.total,
            average = standing.average,
            gamesPlayed = standing.gamesPlayed,
            cells = cells,
        )
        return SeriesTableUi(
            columns = games.indices.filter { games[it].finished }.map { it + 1 },
            ranking = standings.ranking.map { standing ->
                val player = standing.player
                row(standing, finished.map { SeriesCellUi(it.scores.getValue(player), player in it.winners) })
            },
            absent = standings.absent.map { row(it, emptyList()) },
            running = games.any { !it.finished },
        )
    }
}
