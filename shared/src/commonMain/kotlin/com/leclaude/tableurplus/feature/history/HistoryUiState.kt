package com.leclaude.tableurplus.feature.history

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.feature.gamelist.GameListItem
import com.leclaude.tableurplus.feature.gamelist.GameSettingsUi
import com.leclaude.tableurplus.feature.gamelist.GameSummary
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetRequest
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoEndRequest
import com.leclaude.tableurplus.ui.format.Dates
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.number
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map

/** Avancement des parties à montrer. */
enum class HistoryStatus { ALL, IN_PROGRESS, FINISHED }

/** Ce que l'historique montre ; [game] null : tous les jeux. */
data class HistoryFilter(
    val query: String = "",
    val game: PlayableGame? = null,
    val status: HistoryStatus = HistoryStatus.ALL,
)

/** Joueur d'une partie dépliée, dans l'ordre du classement. */
data class HistoryPlayerUi(val name: String, val colorIndex: Int, val total: Int, val winner: Boolean)

/** Partie de l'historique : la ligne visible, puis ce qui se déplie. */
data class HistoryGameUi(val item: GameListItem, val players: List<HistoryPlayerUi>, val settings: GameSettingsUi)

/** Parties utilisées en dernier pendant un mois ; [month] : de 1 à 12, [showYear] : une autre année que la nôtre. */
data class HistoryMonthUi(val year: Int, val month: Int, val showYear: Boolean, val games: List<HistoryGameUi>)

/**
 * État de l'historique.
 *
 * @property hasGames au moins une partie existe, même si le filtre n'en montre aucune.
 * @property targetRequest choix de la cible de la copie d'une partie de Papayoo.
 * @property endRequest fin à repousser avant de copier une partie de Skyjo.
 */
data class HistoryUiState(
    val loading: Boolean = true,
    val now: Long = 0,
    val filter: HistoryFilter = HistoryFilter(),
    val hasGames: Boolean = false,
    val months: List<HistoryMonthUi> = emptyList(),
    val targetRequest: PapayooTargetRequest? = null,
    val endRequest: SkyjoEndRequest? = null,
)

/** Construit la liste de l'historique (docs/REGLES.md, § 4). */
object HistoryUiMapper {

    fun map(
        games: List<GameSummary>,
        players: List<Player>,
        filter: HistoryFilter,
        now: Long,
        zone: TimeZone = TimeZoneContext.System.currentTimeZone(),
    ): List<HistoryMonthUi> {
        val names = players.associate { it.id to it.name }
        val year = Dates.local(now, zone).year
        return games
            .filter { matches(it, filter, names) }
            .groupBy { game -> Dates.local(game.lastActivityAt, zone).let { it.year to it.month.number } }
            .map { (date, inMonth) ->
                HistoryMonthUi(date.first, date.second, date.first != year, inMonth.map { game(it, names) })
            }
    }

    /** Chaque mot cherché doit figurer dans le nom d'un joueur, sans tenir compte des majuscules ni des accents. */
    private fun matches(game: GameSummary, filter: HistoryFilter, names: Map<PlayerId, String>): Boolean {
        val status = when (filter.status) {
            HistoryStatus.ALL -> true
            HistoryStatus.IN_PROGRESS -> !game.finished
            HistoryStatus.FINISHED -> game.finished
        }
        val words = PlayerNames.sortKey(filter.query).split(" ").filter { it.isNotEmpty() }
        val everyone = game.everyone.map { PlayerNames.sortKey(names[it].orEmpty()) }
        return status &&
            (filter.game == null || filter.game == game.game) &&
            words.all { word -> everyone.any { word in it } }
    }

    private fun game(game: GameSummary, names: Map<PlayerId, String>) = HistoryGameUi(
        item = game.toListItem(names),
        players = game.ranking.map {
            HistoryPlayerUi(
                name = names[it.player].orEmpty(),
                colorIndex = game.everyone.indexOf(it.player),
                total = it.total,
                winner = game.finished && it.player in game.winners,
            )
        },
        settings = game.settings,
    )
}
