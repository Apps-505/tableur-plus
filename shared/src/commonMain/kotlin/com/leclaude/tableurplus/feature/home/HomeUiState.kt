package com.leclaude.tableurplus.feature.home

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.feature.gamelist.GameListItem
import com.leclaude.tableurplus.feature.gamelist.GameSettingsUi
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import com.leclaude.tableurplus.feature.gamelist.GameSummary
import com.leclaude.tableurplus.feature.series.SeriesPlaceUi
import com.leclaude.tableurplus.feature.series.SeriesPlaces
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.map

/**
 * État de l'accueil.
 *
 * @property now heure à laquelle l'état a été calculé : les dates sont relatives (« Aujourd'hui », « Hier »).
 * @property currentGame partie non terminée utilisée en dernier.
 * @property recentGames les trois autres parties utilisées en dernier.
 */
data class HomeUiState(
    val loading: Boolean = true,
    val now: Long = 0,
    val currentGame: CurrentGameUi? = null,
    val recentGames: List<GameListItem> = emptyList(),
)

/** Partie en cours ; [players] : par ordre alphabétique, [series] : ses séries. */
data class CurrentGameUi(
    val game: PlayableGame,
    val gameId: Long,
    val players: List<HomePlayerUi>,
    val savedAt: Long,
    val settings: GameSettingsUi,
    val series: List<SeriesPlaceUi> = emptyList(),
)

/**
 * [progress] : part de la cible ou de la limite déjà atteinte, entre 0 et 1 ; null dans une partie sans limite.
 * [badge] : rang affiché sur l'icône (1 à 3), ou null.
 */
data class HomePlayerUi(val name: String, val colorIndex: Int, val total: Int, val progress: Float?, val badge: Int?)

/** Construit l'état de l'accueil à partir des parties et des joueurs (docs/REGLES.md, § 3). */
object HomeUiMapper {
    private const val LAST_BADGE = 3
    private const val SMALL_TABLE = 3
    private const val RECENT_GAMES = 3

    fun map(
        papayoo: List<PapayooSavedGame>,
        skyjo: List<SkyjoSavedGame>,
        players: List<Player>,
        now: Long,
        series: List<Series> = emptyList(),
    ): HomeUiState {
        val names = players.associate { it.id to it.name }
        val games = GameSummaries.of(papayoo, skyjo)
        val current = games.firstOrNull { !it.finished }
        return HomeUiState(
            loading = false,
            now = now,
            currentGame = current?.let { currentGame(it, names, SeriesPlaces.of(it.id, series, games)) },
            recentGames = games.filter { it !== current }.take(RECENT_GAMES).map { it.toListItem(names) },
        )
    }

    /** Rang à afficher : les trois premiers, ou le seul premier jusqu'à [SMALL_TABLE] joueurs ; rien sans manche. */
    private fun badge(place: Int, game: GameSummary): Int? {
        val last = if (game.ranking.size <= SMALL_TABLE) 1 else LAST_BADGE
        return place.takeIf { game.roundsPlayed > 0 && it <= last }
    }

    private fun currentGame(game: GameSummary, names: Map<PlayerId, String>, series: List<SeriesPlaceUi>) =
        CurrentGameUi(
            game = game.game,
            gameId = game.id,
            players = game.ranking
                .map { ranked ->
                    HomePlayerUi(
                        name = names[ranked.player].orEmpty(),
                        colorIndex = game.everyone.indexOf(ranked.player),
                        total = ranked.total,
                        progress = ranked.progress,
                        badge = badge(ranked.place, game),
                    )
                }
                .sortedBy { PlayerNames.sortKey(it.name) },
            savedAt = game.lastActivityAt,
            settings = game.settings,
            series = series,
        )
}
