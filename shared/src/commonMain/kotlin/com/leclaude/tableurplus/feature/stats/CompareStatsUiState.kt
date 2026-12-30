package com.leclaude.tableurplus.feature.stats

import com.leclaude.tableurplus.feature.players.PlayerRowUi
import com.leclaude.tableurplus.ui.games.ShownGame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.Boolean
import kotlin.collections.List

/**
 * Statistiques comparées des joueurs d'une partie.
 *
 * @property found faux si la partie n'existe plus.
 * @property choices jeux à proposer : ceux qui ont leurs écrans, et les compteurs auxquels l'un d'eux a joué.
 * @property selected jeu choisi, null pour tous les jeux.
 * @property players une ligne par joueur, le meilleur d'abord.
 * @property means moyenne par manche de chacun, une liste par jeu affiché.
 */
data class CompareStatsUiState(
    val loading: Boolean = true,
    val found: Boolean = true,
    val choices: List<ShownGame> = emptyList(),
    val selected: ShownGame? = null,
    val players: List<ComparedPlayerUi> = emptyList(),
    val means: List<RoundMeansUi> = emptyList(),
)

/** Parties terminées, victoires et place moyenne d'un joueur. */
data class ComparedPlayerUi(val player: PlayerRowUi, val summary: PlacesUi) {
    val winShare: Double get() = if (summary.places.isEmpty()) 0.0 else summary.wins.toDouble() / summary.places.size
}

/** Moyennes par manche à un jeu, la meilleure d'abord ; un joueur sans manche n'y est pas. */
data class RoundMeansUi(val game: ShownGame, val means: List<PlayerMeanUi>)

data class PlayerMeanUi(val player: PlayerRowUi, val mean: Double)

/** Construit l'état de l'écran à partir des statistiques de chaque joueur (docs/REGLES.md, § 7). */
object CompareStatsUiMapper {

    /** Meilleure part de victoires, puis meilleure place moyenne ; sans partie terminée, en dernier. */
    private val bestFirst = compareBy<ComparedPlayerUi> { it.summary.places.isEmpty() }
        .thenByDescending { it.winShare }
        .thenBy { it.summary.average }

    /** [selectedKey] : [ShownGame.key] du jeu choisi, null pour tous. */
    fun map(stats: List<Pair<PlayerRowUi, List<GameStatsUi>>>, selectedKey: String?): CompareStatsUiState {
        val choices = GameStatsUi.choices(stats.flatMap { (_, all) -> all })
        val selected = choices.firstOrNull { it.key == selectedKey }
        val games = choices.filter { selected == null || it == selected }
        return CompareStatsUiState(
            loading = false,
            choices = choices,
            selected = selected,
            players = stats
                .map { (player, all) -> ComparedPlayerUi(player, PlacesUi.of(all.filter { it.game in games })) }
                .sortedWith(bestFirst),
            means = games.map { RoundMeansUi(it, means(stats, it)) }.filter { it.means.isNotEmpty() },
        )
    }

    private fun means(stats: List<Pair<PlayerRowUi, List<GameStatsUi>>>, game: ShownGame): List<PlayerMeanUi> {
        val ofGame = stats.map { (player, all) -> player to all.first { it.game == game }.common }
        val order = ofGame.firstOrNull()?.second?.order ?: return emptyList()
        return ofGame
            .mapNotNull { (player, common) -> common.roundScores?.let { PlayerMeanUi(player, it.mean) } }
            .sortedWith(compareBy(order.bestFirst()) { it.mean })
    }
}
