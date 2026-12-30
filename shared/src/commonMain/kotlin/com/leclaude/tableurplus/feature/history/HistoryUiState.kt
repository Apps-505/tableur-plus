package com.leclaude.tableurplus.feature.history

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.feature.counter.game.CounterEndRequest
import com.leclaude.tableurplus.feature.gamelist.GameRowUi
import com.leclaude.tableurplus.feature.gamelist.GameSummary
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetRequest
import com.leclaude.tableurplus.feature.series.SeriesOptionUi
import com.leclaude.tableurplus.feature.series.SeriesUiMapper
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoEndRequest
import com.leclaude.tableurplus.ui.format.Dates
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownCounter
import com.leclaude.tableurplus.ui.games.ShownGame
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.number

/** Avancement des parties à montrer. */
enum class HistoryStatus { ALL, IN_PROGRESS, FINISHED }

/** Ce que l'historique montre ; [game] null : tous les jeux. */
data class HistoryFilter(
    val query: String = "",
    val game: PlayableGame? = null,
    val status: HistoryStatus = HistoryStatus.ALL,
)

/** Élément de l'historique : une partie, ou une série et ses parties. */
sealed interface HistoryEntryUi {
    val games: List<GameRowUi>

    data class OfGame(val game: GameRowUi) : HistoryEntryUi {
        override val games: List<GameRowUi> get() = listOf(game)
    }

    /**
     * @property gameCount toutes les parties de la série, même celles que le filtre cache.
     * @property leaders joueurs en tête du cumul ; vide tant qu'aucune partie n'est terminée.
     */
    data class OfSeries(
        val id: Long,
        val name: String,
        val gameCount: Int,
        val leaders: List<String>,
        override val games: List<GameRowUi>,
    ) : HistoryEntryUi
}

/** Séries d'une partie en cours de choix. */
data class HistorySeriesPickerUi(val game: ShownGame, val options: List<SeriesOptionUi>)

/** Parties et séries d'un mois ; [month] : de 1 à 12, [showYear] : une autre année que la nôtre. */
data class HistoryMonthUi(val year: Int, val month: Int, val showYear: Boolean, val entries: List<HistoryEntryUi>)

/**
 * État de l'historique.
 *
 * @property hasGames au moins une partie existe, même si le filtre n'en montre aucune.
 * @property targetRequest choix de la cible de la copie d'une partie de Papayoo.
 * @property endRequest fin à repousser avant de copier une partie de Skyjo.
 * @property counterEndRequest fin à remplacer avant de copier une partie d'un compteur.
 * @property seriesPicker choix des séries d'une partie.
 */
data class HistoryUiState(
    val loading: Boolean = true,
    val now: Long = 0,
    val filter: HistoryFilter = HistoryFilter(),
    val hasGames: Boolean = false,
    val months: List<HistoryMonthUi> = emptyList(),
    val targetRequest: PapayooTargetRequest? = null,
    val endRequest: SkyjoEndRequest? = null,
    val counterEndRequest: CounterEndRequest? = null,
    val seriesPicker: HistorySeriesPickerUi? = null,
)

/** Construit la liste de l'historique (docs/REGLES.md, § 4 et 9). */
object HistoryUiMapper {

    /** [games] : de la dernière utilisée à la plus ancienne. Une partie de plusieurs séries est dans chacune. */
    fun map(
        games: List<GameSummary>,
        players: List<Player>,
        filter: HistoryFilter,
        now: Long,
        series: List<Series> = emptyList(),
        zone: TimeZone = TimeZoneContext.System.currentTimeZone(),
    ): List<HistoryMonthUi> {
        val names = players.associate { it.id to it.name }
        val year = Dates.local(now, zone).year
        val inSeries = series.flatMap { it.gameIds }.toSet()
        val alone = games
            .filter { it.id !in inSeries && matches(it, filter, names) }
            .map { it.lastActivityAt to HistoryEntryUi.OfGame(GameRowUi.of(it, names)) }
        val grouped = series.mapNotNull { one -> grouped(one, games.filter { it.id in one.gameIds }, filter, names) }
        return (alone + grouped)
            .sortedByDescending { (usedAt, _) -> usedAt }
            .groupBy { (usedAt, _) -> Dates.local(usedAt, zone).let { it.year to it.month.number } }
            .map { (date, entries) ->
                HistoryMonthUi(date.first, date.second, date.first != year, entries.map { (_, entry) -> entry })
            }
    }

    /** Série et ses parties à montrer, avec la date de la dernière utilisée ; null si le filtre les cache toutes. */
    private fun grouped(
        series: Series,
        games: List<GameSummary>,
        filter: HistoryFilter,
        names: Map<PlayerId, String>,
    ): Pair<Long, HistoryEntryUi>? {
        val shown = games.filter { matches(it, filter, names, series.name) }
        if (shown.isEmpty()) return null
        return shown.maxOf { it.lastActivityAt } to HistoryEntryUi.OfSeries(
            id = series.id,
            name = series.name,
            gameCount = games.size,
            leaders = SeriesUiMapper.standings(games).leaders
                .map { names[it].orEmpty() }
                .sortedBy(PlayerNames::sortKey),
            games = shown.map { GameRowUi.of(it, names) },
        )
    }

    /**
     * Chaque mot cherché doit figurer dans le nom d'un joueur, de la série ou du compteur, sans tenir compte des
     * majuscules ni des accents.
     */
    private fun matches(
        game: GameSummary,
        filter: HistoryFilter,
        names: Map<PlayerId, String>,
        series: String = "",
    ): Boolean {
        val status = when (filter.status) {
            HistoryStatus.ALL -> true
            HistoryStatus.IN_PROGRESS -> !game.finished
            HistoryStatus.FINISHED -> game.finished
        }
        val words = PlayerNames.sortKey(filter.query).split(" ").filter { it.isNotEmpty() }
        val counter = (game.game as? ShownCounter)?.name.orEmpty()
        val searched = (game.everyone.map { names[it].orEmpty() } + series + counter).map(PlayerNames::sortKey)
        return status &&
            (filter.game == null || filter.game == game.game.playable) &&
            words.all { word -> searched.any { word in it } }
    }
}
