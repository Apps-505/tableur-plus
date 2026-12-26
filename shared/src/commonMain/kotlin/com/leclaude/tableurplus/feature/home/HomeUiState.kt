package com.leclaude.tableurplus.feature.home

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.skyjo.model.GameEnd
import com.leclaude.tableurplus.feature.skyjo.game.limitProgress
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.map
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame as PapayooGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame as SkyjoGame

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
    val end: HomeEnd,
)

/** Fin de la partie en cours, propre à chaque jeu. */
sealed interface HomeEnd {
    data class Papayoo(val target: Int) : HomeEnd

    data class Skyjo(val end: GameEnd) : HomeEnd
}

/**
 * [progress] : part de la cible ou de la limite déjà atteinte, entre 0 et 1 ; null dans une partie sans limite.
 * [badge] : rang affiché sur l'icône (1 à 3), ou null.
 */
data class HomePlayerUi(val name: String, val colorIndex: Int, val total: Int, val progress: Float?, val badge: Int?)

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

    /** Ce que l'accueil lit d'une partie, quel que soit le jeu. */
    private data class Summary(
        val game: PlayableGame,
        val id: Long,
        val createdAt: Long,
        val lastActivityAt: Long,
        val finished: Boolean,
        val everyone: List<PlayerId>,
        val playerCount: Int,
        val roundsPlayed: Int,
        val ranking: List<Ranked>,
        val winners: Collection<PlayerId>,
        val end: HomeEnd,
    )

    private data class Ranked(val player: PlayerId, val total: Int, val place: Int, val progress: Float?)

    fun map(papayoo: List<PapayooGame>, skyjo: List<SkyjoGame>, players: List<Player>, now: Long): HomeUiState {
        val names = players.associate { it.id to it.name }
        val games = (papayoo.map(::summary) + skyjo.map(::summary))
            .sortedWith(compareByDescending<Summary> { it.lastActivityAt }.thenByDescending { it.createdAt })
        val current = games.firstOrNull { !it.finished }
        return HomeUiState(
            loading = false,
            now = now,
            currentGame = current?.let { currentGame(it, names) },
            recentGames = games.filter { it !== current }.map { recentGame(it, names) },
        )
    }

    private fun summary(game: PapayooGame) = Summary(
        game = PlayableGame.PAPAYOO,
        id = game.id,
        createdAt = game.createdAt,
        lastActivityAt = game.lastActivityAt,
        finished = game.isFinished,
        everyone = game.progress.allPlayers,
        playerCount = game.progress.setup.players.size,
        roundsPlayed = game.progress.rounds.size,
        ranking = game.progress.ranking.map {
            Ranked(it.player, it.total, it.place, (it.total.toFloat() / game.target).coerceIn(0f, 1f))
        },
        winners = game.progress.winners,
        end = HomeEnd.Papayoo(game.target),
    )

    private fun summary(game: SkyjoGame): Summary {
        val settings = game.progress.setup.settings
        return Summary(
            game = PlayableGame.SKYJO,
            id = game.id,
            createdAt = game.createdAt,
            lastActivityAt = game.lastActivityAt,
            finished = game.isFinished,
            everyone = game.progress.allPlayers,
            playerCount = game.progress.setup.players.size,
            roundsPlayed = game.progress.rounds.size,
            ranking = game.progress.ranking.map { ranked ->
                Ranked(
                    ranked.player,
                    ranked.total,
                    ranked.place,
                    settings.pointLimit?.let { limitProgress(ranked.total, it) },
                )
            },
            winners = game.progress.winners,
            end = HomeEnd.Skyjo(settings.end),
        )
    }

    /** Rang à afficher : les trois premiers, ou le seul premier jusqu'à [SMALL_TABLE] joueurs ; rien sans manche. */
    private fun badge(place: Int, game: Summary): Int? {
        val last = if (game.ranking.size <= SMALL_TABLE) 1 else LAST_BADGE
        return place.takeIf { game.roundsPlayed > 0 && it <= last }
    }

    private fun currentGame(game: Summary, names: Map<PlayerId, String>) = CurrentGameUi(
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
        end = game.end,
    )

    private fun recentGame(game: Summary, names: Map<PlayerId, String>) = RecentGameUi(
        game = game.game,
        gameId = game.id,
        leaders = game.winners
            .takeIf { game.roundsPlayed > 0 }
            .orEmpty()
            .map { LeaderUi(names[it].orEmpty(), game.everyone.indexOf(it)) }
            .sortedBy { PlayerNames.sortKey(it.name) },
        finished = game.finished,
        playerCount = game.playerCount,
        roundsPlayed = game.roundsPlayed,
        savedAt = game.lastActivityAt,
    )
}
