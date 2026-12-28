package com.leclaude.tableurplus.feature.home

import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.series.Series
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
 * @property currentGame dernière partie utilisée, si elle est en cours.
 * @property finishedGame dernière partie utilisée, si elle est terminée.
 * @property recentGames trois autres parties au plus ; celles à afficher : fonction du même nom.
 */
data class HomeUiState(
    val loading: Boolean = true,
    val now: Long = 0,
    val currentGame: CurrentGameUi? = null,
    val finishedGame: FinishedGameUi? = null,
    val recentGames: List<GameListItem> = emptyList(),
) {
    /**
     * Les [count] parties à lister : les dernières utilisées. Si la carte du haut montre une partie terminée, la
     * dernière partie en cours reste toujours dans la liste, au besoin à la place de la plus ancienne.
     */
    fun recentGames(count: Int): List<GameListItem> {
        val last = recentGames.take(count)
        val current = recentGames.firstOrNull { !it.finished }
        val missing = count > 0 && finishedGame != null && current != null && current !in last
        return if (missing) last.dropLast(1) + current else last
    }
}

/** Partie en cours ; [players] : par ordre alphabétique, [series] : ses séries. */
data class CurrentGameUi(
    val game: PlayableGame,
    val gameId: Long,
    val players: List<HomePlayerUi>,
    val savedAt: Long,
    val settings: GameSettingsUi,
    val series: List<SeriesPlaceUi> = emptyList(),
)

/** Partie terminée ; [item] : ses gagnants et sa date, [series] : ses séries. */
data class FinishedGameUi(
    val item: GameListItem,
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
        saved: List<SavedGame>,
        players: List<Player>,
        now: Long,
        series: List<Series> = emptyList(),
    ): HomeUiState {
        val names = players.associate { it.id to it.name }
        val games = GameSummaries.of(saved)
        val last = games.firstOrNull() ?: return HomeUiState(loading = false, now = now)
        val places = SeriesPlaces.of(last.id, series, games)
        val state = HomeUiState(
            loading = false,
            now = now,
            currentGame = if (last.finished) null else currentGame(last, names, places),
            finishedGame = if (last.finished) FinishedGameUi(last.toListItem(names), last.settings, places) else null,
            recentGames = games.drop(1).map { it.toListItem(names) },
        )
        return state.copy(recentGames = state.recentGames(RECENT_GAMES))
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
