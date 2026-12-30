package com.leclaude.tableurplus.feature.stats

import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.stats.PapayooPlayerStats
import com.leclaude.tableurplus.domain.skyjo.stats.SkyjoPlayerStats
import com.leclaude.tableurplus.domain.stats.GameStats
import com.leclaude.tableurplus.domain.stats.RoundBins
import com.leclaude.tableurplus.domain.stats.averageOrNull
import com.leclaude.tableurplus.feature.achievements.AchievementsUi
import com.leclaude.tableurplus.feature.players.PlayerRowUi
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownGame
import kotlinx.coroutines.flow.map
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.collections.List

/**
 * Statistiques d'un joueur.
 *
 * @property player null pendant le chargement, ou s'il vient d'être supprimé.
 * @property selected jeu choisi, null pour tous les jeux.
 * @property summary victoires et places, pour le choix [selected].
 * @property games détail de chaque jeu auquel il a joué, pour le choix [selected].
 * @property achievements ses succès, à tous les jeux quel que soit le choix.
 */
data class PlayerStatsUiState(
    val loading: Boolean = true,
    val now: Long = 0,
    val player: PlayerRowUi? = null,
    val roundsPlayed: Int = 0,
    val selected: ShownGame? = null,
    val summary: PlacesUi = PlacesUi(),
    val games: List<GameStatsUi> = emptyList(),
    val achievements: AchievementsUi = AchievementsUi.NONE,
)

/** Place obtenue à une partie terminée. */
data class PlaceUi(val place: Int, val game: ShownGame)

/** Parties terminées, un ou plusieurs jeux ; [places] : de la plus ancienne à la plus récente. */
data class PlacesUi(val places: List<PlaceUi> = emptyList()) {
    val wins: Int get() = places.count { it.place == 1 }

    val average: Double? get() = places.map { it.place }.averageOrNull()

    val recent: List<PlaceUi> get() = places.takeLast(RECENT)

    companion object {
        private const val RECENT = 5

        fun of(stats: List<GameStatsUi>) = PlacesUi(
            stats
                .flatMap { game -> game.common.results.map { game.game to it } }
                .sortedBy { (_, result) -> result.finishedAt }
                .map { (game, result) -> PlaceUi(result.place, game) },
        )
    }
}

/** Statistiques d'un joueur à un jeu. */
sealed interface GameStatsUi {
    val game: ShownGame
    val common: GameStats
    val bins: RoundBins

    data class Papayoo(val stats: PapayooPlayerStats) : GameStatsUi {
        override val game get() = PlayableGame.PAPAYOO
        override val common get() = stats.common
        override val bins get() = PapayooPlayerStats.BINS
    }

    data class Skyjo(val stats: SkyjoPlayerStats) : GameStatsUi {
        override val game get() = PlayableGame.SKYJO
        override val common get() = stats.common
        override val bins get() = SkyjoPlayerStats.BINS
    }

    companion object {
        /** Statistiques de [player] à chaque jeu, même sans partie, à partir des parties de tous les jeux. */
        fun ofAll(player: PlayerId, games: List<SavedGame>): List<GameStatsUi> =
            PlayableGame.entries.map { of(it, player, games) }

        private fun of(game: PlayableGame, player: PlayerId, games: List<SavedGame>): GameStatsUi = when (game) {
            PlayableGame.PAPAYOO ->
                Papayoo(PapayooPlayerStats.of(player, games.filterIsInstance<SavedGame.Papayoo>().map { it.game }))

            PlayableGame.SKYJO ->
                Skyjo(SkyjoPlayerStats.of(player, games.filterIsInstance<SavedGame.Skyjo>().map { it.game }))
        }
    }
}

/** Construit l'état de l'écran à partir des statistiques de chaque jeu (docs/REGLES.md, § 7). */
object PlayerStatsUiMapper {

    fun map(player: PlayerRowUi, stats: List<GameStatsUi>, selected: ShownGame?, now: Long): PlayerStatsUiState {
        val played = stats.filter { it.common.gamesPlayed > 0 }
        val shown = played.filter { selected == null || it.game == selected }
        return PlayerStatsUiState(
            loading = false,
            now = now,
            player = player,
            roundsPlayed = played.sumOf { it.common.roundsPlayed },
            selected = selected,
            summary = PlacesUi.of(shown),
            games = shown,
        )
    }
}
