package com.leclaude.tableurplus.feature.ranking

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.stats.PlayerRanking
import com.leclaude.tableurplus.domain.stats.PlayerRecord
import com.leclaude.tableurplus.domain.stats.RankedRecord
import com.leclaude.tableurplus.domain.stats.RankingSort
import com.leclaude.tableurplus.feature.players.PlayerRowUi
import com.leclaude.tableurplus.ui.games.ShownGame
import kotlin.Boolean
import kotlin.Int
import kotlin.collections.List
import kotlin.collections.Map

/** Parties comptées : toutes, ou celles finies depuis le 1er janvier. */
enum class RankingPeriod { ALWAYS, THIS_YEAR }

/** Choix en haut de l'écran. [game] null : tous les jeux. */
data class RankingChoice(
    val game: ShownGame? = null,
    val period: RankingPeriod = RankingPeriod.ALWAYS,
    val sort: RankingSort = RankingSort.SHARE,
)

/**
 * Classement des joueurs.
 *
 * @property games jeux à proposer.
 * @property ranked joueurs classés, du premier au dernier ; les ex æquo par ordre alphabétique.
 * @property unranked joueurs ayant trop peu de parties terminées, par ordre alphabétique.
 */
data class RankingUiState(
    val loading: Boolean = true,
    val games: List<ShownGame> = emptyList(),
    val choice: RankingChoice = RankingChoice(),
    val ranked: List<RankedPlayerUi> = emptyList(),
    val unranked: List<UnrankedPlayerUi> = emptyList(),
) {
    /** Marches du podium : pas plus que de joueurs classés. Celle que saute une égalité reste, vide. */
    val podium: List<PodiumStepUi>
        get() = (1..minOf(PODIUM_STEPS, ranked.size)).map { place ->
            PodiumStepUi(place, ranked.filter { it.place == place })
        }

    private companion object {
        const val PODIUM_STEPS = 3
    }
}

data class RankedPlayerUi(val place: Int, val player: PlayerRowUi, val record: PlayerRecord)

data class UnrankedPlayerUi(val player: PlayerRowUi, val games: Int)

data class PodiumStepUi(val place: Int, val players: List<RankedPlayerUi>)

/** Ajoute les noms et les icônes au classement (docs/REGLES.md, § 7). */
object RankingUiMapper {

    /** [players] : tous les joueurs, par ordre alphabétique. */
    fun map(
        ranking: PlayerRanking,
        players: List<PlayerRowUi>,
        choice: RankingChoice,
        games: List<ShownGame>,
    ): RankingUiState {
        val ranked: Map<PlayerId, RankedRecord> = ranking.ranked.associateBy { it.record.player }
        val unranked = ranking.unranked.associateBy { it.player }
        return RankingUiState(
            loading = false,
            games = games,
            choice = choice,
            ranked = players
                .mapNotNull { player -> ranked[player.id]?.let { RankedPlayerUi(it.place, player, it.record) } }
                .sortedBy { it.place },
            unranked = players.mapNotNull { player ->
                unranked[player.id]?.let { UnrankedPlayerUi(player, it.games) }
            },
        )
    }
}
