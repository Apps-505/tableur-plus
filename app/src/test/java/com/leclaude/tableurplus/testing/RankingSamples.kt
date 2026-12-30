package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.stats.PlayerRecord
import com.leclaude.tableurplus.domain.stats.RankingSort
import com.leclaude.tableurplus.feature.players.PlayerRowUi
import com.leclaude.tableurplus.feature.ranking.RankedPlayerUi
import com.leclaude.tableurplus.feature.ranking.RankingChoice
import com.leclaude.tableurplus.feature.ranking.RankingUiState
import com.leclaude.tableurplus.feature.ranking.UnrankedPlayerUi
import com.leclaude.tableurplus.ui.games.PlayableGame

/** Classement d'exemple : huit joueurs classés, dont deux ex æquo au pourcentage, et deux sans rang. */
object RankingSamples {
    private fun player(id: Int, name: String, icon: String) =
        PlayerRowUi(PlayerId(id.toLong()), name, icon, colorIndex = id - 1, gamesPlayed = 0)

    private fun ranked(place: Int, player: PlayerRowUi, games: Int, wins: Int, averagePlace: Double) =
        RankedPlayerUi(place, player, PlayerRecord(player.id, games, wins, averagePlace))

    private val byShare = listOf(
        ranked(1, player(1, "Camille", "fox"), games = 24, wins = 9, averagePlace = 2.2),
        ranked(2, player(2, "Paul", "octopus"), games = 17, wins = 6, averagePlace = 2.4),
        ranked(3, player(3, "Inès", "owl"), games = 31, wins = 10, averagePlace = 2.5),
        ranked(4, player(4, "Marie-Christine", "butterfly"), games = 12, wins = 3, averagePlace = 2.9),
        ranked(5, player(6, "Hugo", "dolphin"), games = 10, wins = 2, averagePlace = 3.0),
        ranked(5, player(5, "Léa", "sunflower"), games = 20, wins = 4, averagePlace = 3.0),
        ranked(7, player(7, "Papi Jo", "accordion"), games = 14, wins = 2, averagePlace = 3.6),
        ranked(8, player(8, "Maximilien-Alexandre", "penguin"), games = 9, wins = 1, averagePlace = 3.8),
    )

    private val unranked = listOf(
        UnrankedPlayerUi(player(9, "Sam", "bear"), games = 3),
        UnrankedPlayerUi(player(10, "Zoé", "cactus"), games = 1),
    )

    /** Au nombre de victoires, il n'y a plus d'ex æquo. */
    fun state(sort: RankingSort = RankingSort.SHARE) = RankingUiState(
        loading = false,
        games = listOf(PlayableGame.PAPAYOO, PlayableGame.SKYJO),
        choice = RankingChoice(sort = sort),
        ranked = when (sort) {
            RankingSort.SHARE -> byShare

            RankingSort.WINS ->
                byShare
                    .sortedWith(compareByDescending<RankedPlayerUi> { it.record.wins }.thenBy { it.place })
                    .mapIndexed { index, player -> player.copy(place = index + 1) }
        },
        unranked = unranked,
    )

    /** Deux premiers ex æquo : la deuxième marche reste vide. */
    fun tied(): RankingUiState {
        val (first, second) = byShare
        return state().copy(
            ranked = listOf(first, second.copy(place = 1, record = first.record.copy(player = second.player.id))) +
                byShare.drop(2),
        )
    }
}
