package com.leclaude.tableurplus.feature.stats

import com.leclaude.tableurplus.domain.counter.stats.CounterPlayerStats
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.stats.PapayooPlayerStats
import com.leclaude.tableurplus.domain.skullking.stats.SkullKingPlayerStats
import com.leclaude.tableurplus.domain.skyjo.stats.SkyjoPlayerStats
import com.leclaude.tableurplus.domain.stats.GameStats
import com.leclaude.tableurplus.domain.stats.RoundBins
import com.leclaude.tableurplus.domain.stats.averageOrNull
import com.leclaude.tableurplus.feature.achievements.AchievementsUi
import com.leclaude.tableurplus.feature.players.PlayerRowUi
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownCounter
import com.leclaude.tableurplus.ui.games.ShownGame
import com.leclaude.tableurplus.ui.games.ShownGames
import kotlinx.coroutines.flow.map
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.collections.List

/**
 * Statistiques d'un joueur.
 *
 * @property player null pendant le chargement, ou s'il vient d'être supprimé.
 * @property choices jeux à proposer : ceux qui ont leurs écrans, et les compteurs auxquels il a joué.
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
    val choices: List<ShownGame> = emptyList(),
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

    /** Tranches de la répartition des manches ; null : elle ne s'affiche pas. */
    val bins: RoundBins?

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

    data class Counter(override val game: ShownCounter, override val common: GameStats) : GameStatsUi {
        override val bins get() = null
    }

    data class SkullKing(val stats: SkullKingPlayerStats) : GameStatsUi {
        override val game get() = PlayableGame.SKULL_KING
        override val common get() = stats.common
        override val bins get() = SkullKingPlayerStats.BINS
    }

    companion object {
        /** Statistiques de [player] à chaque jeu et à chaque compteur, même sans partie de lui. */
        fun ofAll(player: PlayerId, games: List<SavedGame>): List<GameStatsUi> =
            PlayableGame.entries.flatMap { of(it, player, games) }

        private fun of(game: PlayableGame, player: PlayerId, games: List<SavedGame>): List<GameStatsUi> = when (game) {
            PlayableGame.PAPAYOO -> {
                val mine = games.filterIsInstance<SavedGame.Papayoo>().map { it.game }
                listOf(Papayoo(PapayooPlayerStats.of(player, mine)))
            }

            PlayableGame.SKYJO -> {
                val mine = games.filterIsInstance<SavedGame.Skyjo>().map { it.game }
                listOf(Skyjo(SkyjoPlayerStats.of(player, mine)))
            }

            PlayableGame.SKULL_KING -> {
                val mine = games.filterIsInstance<SavedGame.SkullKing>().map { it.game }
                listOf(SkullKing(SkullKingPlayerStats.of(player, mine)))
            }

            PlayableGame.COUNTER -> ShownGames.counters(games).map { all ->
                val counter = all.first().game.counter
                Counter(ShownCounter.of(counter), CounterPlayerStats.of(player, all.map { it.game }, counter.order))
            }
        }

        /** Jeux à proposer : un compteur seulement si l'une de ces statistiques en a une partie. */
        fun choices(stats: List<GameStatsUi>): List<ShownGame> = stats
            .filter { it.game is PlayableGame || it.common.gamesPlayed > 0 }
            .map { it.game }
            .distinct()
    }
}

/** Construit l'état de l'écran à partir des statistiques de chaque jeu (docs/REGLES.md, § 7). */
object PlayerStatsUiMapper {

    /** [selectedKey] : [ShownGame.key] du jeu choisi, null pour tous. */
    fun map(player: PlayerRowUi, stats: List<GameStatsUi>, selectedKey: String?, now: Long): PlayerStatsUiState {
        val choices = GameStatsUi.choices(stats)
        val selected = choices.firstOrNull { it.key == selectedKey }
        val played = stats.filter { it.common.gamesPlayed > 0 }
        val shown = played.filter { selected == null || it.game == selected }
        return PlayerStatsUiState(
            loading = false,
            now = now,
            player = player,
            roundsPlayed = played.sumOf { it.common.roundsPlayed },
            choices = choices,
            selected = selected,
            summary = PlacesUi.of(shown),
            games = shown,
        )
    }
}
