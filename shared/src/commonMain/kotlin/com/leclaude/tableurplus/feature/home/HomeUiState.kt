package com.leclaude.tableurplus.feature.home

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.papayoo.rules.GameLifecycle
import com.leclaude.tableurplus.domain.papayoo.rules.SavedGame
import com.leclaude.tableurplus.ui.games.PlayableGame

/**
 * État de l'accueil.
 *
 * @property now heure à laquelle l'état a été calculé : les dates sont relatives (« Aujourd'hui », « Hier »).
 * @property currentGame partie non terminée utilisée en dernier.
 * @property recentGames les autres parties, de la dernière utilisée à la plus ancienne.
 */
data class HomeUiState(
    val loading: Boolean = true,
    val now: Long = 0,
    val currentGame: CurrentGameUi? = null,
    val recentGames: List<RecentGameUi> = emptyList(),
)

/** Partie en cours ; [players] : par ordre alphabétique. */
data class CurrentGameUi(
    val game: PlayableGame,
    val gameId: Long,
    val players: List<HomePlayerUi>,
    val savedAt: Long,
    val target: Int,
)

/** [progress] : part de la cible déjà atteinte, entre 0 et 1. [badge] : rang affiché sur l'icône (1 à 3), ou null. */
data class HomePlayerUi(val name: String, val colorIndex: Int, val total: Int, val progress: Float, val badge: Int?)

/** Joueur en tête ou gagnant, avec sa couleur dans la partie. */
data class LeaderUi(val name: String, val colorIndex: Int)

/** Partie de la liste ; [leaders] : en tête ou gagnants, vide si aucune manche n'est jouée. */
data class RecentGameUi(
    val game: PlayableGame,
    val gameId: Long,
    val leaders: List<LeaderUi>,
    val finished: Boolean,
    val playerCount: Int,
    val roundsPlayed: Int,
    val savedAt: Long,
)

/** Construit l'état de l'accueil à partir des parties et des joueurs (docs/REGLES.md, § 3). */
object HomeUiMapper {
    private const val LAST_BADGE = 3
    private const val SMALL_TABLE = 3

    fun map(games: List<SavedGame>, players: List<Player>, now: Long): HomeUiState {
        val names = players.associate { it.id to it.name }
        val current = GameLifecycle.current(games)
        return HomeUiState(
            loading = false,
            now = now,
            currentGame = current?.let { currentGame(it, names) },
            recentGames = games
                .filter { it.id != current?.id }
                .sortedWith(compareByDescending<SavedGame> { it.lastActivityAt }.thenByDescending { it.createdAt })
                .map { recentGame(it, names) },
        )
    }

    /** Rang à afficher : les trois premiers, ou le seul premier jusqu'à [SMALL_TABLE] joueurs ; rien sans manche. */
    private fun badge(place: Int, playerCount: Int, roundsPlayed: Int): Int? {
        val last = if (playerCount <= SMALL_TABLE) 1 else LAST_BADGE
        return place.takeIf { roundsPlayed > 0 && it <= last }
    }

    private fun currentGame(game: SavedGame, names: Map<PlayerId, String>): CurrentGameUi {
        val progress = game.progress
        val ranking = progress.ranking
        return CurrentGameUi(
            game = PlayableGame.PAPAYOO,
            gameId = game.id,
            players = ranking
                .map { ranked ->
                    HomePlayerUi(
                        name = names[ranked.player].orEmpty(),
                        colorIndex = progress.allPlayers.indexOf(ranked.player),
                        total = ranked.total,
                        progress = (ranked.total.toFloat() / game.target).coerceIn(0f, 1f),
                        badge = badge(ranked.place, ranking.size, progress.rounds.size),
                    )
                }
                .sortedBy { PlayerNames.sortKey(it.name) },
            savedAt = game.lastActivityAt,
            target = game.target,
        )
    }

    private fun recentGame(game: SavedGame, names: Map<PlayerId, String>): RecentGameUi {
        val progress = game.progress
        return RecentGameUi(
            game = PlayableGame.PAPAYOO,
            gameId = game.id,
            leaders = progress.winners
                .takeIf { progress.rounds.isNotEmpty() }
                .orEmpty()
                .map { LeaderUi(names[it].orEmpty(), progress.allPlayers.indexOf(it)) }
                .sortedBy { PlayerNames.sortKey(it.name) },
            finished = game.isFinished,
            playerCount = progress.setup.players.size,
            roundsPlayed = progress.rounds.size,
            savedAt = game.lastActivityAt,
        )
    }
}
