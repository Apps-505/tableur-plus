package com.leclaude.tableurplus.feature.ranking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.stats.PlayerRanking
import com.leclaude.tableurplus.domain.stats.RankingSort
import com.leclaude.tableurplus.feature.players.playerRows
import com.leclaude.tableurplus.ui.format.Dates
import com.leclaude.tableurplus.ui.games.ShownGame
import com.leclaude.tableurplus.ui.games.ShownGames
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Classement de tous les joueurs, selon le jeu, la période et le tri choisis. Les choix ne sont pas gardés. */
class RankingViewModel(
    playerRepository: PlayerRepository,
    allGamesRepository: AllGamesRepository,
    timeSource: TimeSource,
) : ViewModel() {

    private val choice = MutableStateFlow(RankingChoice())

    val uiState: StateFlow<RankingUiState> = combine(
        playerRepository.observePlayers(),
        allGamesRepository.observeGames(),
        choice,
    ) { players, games, asked ->
        val shown = ShownGames.of(games)
        // Compteur sans partie, ou renommé depuis : tous les jeux, ou son nouveau nom.
        val choice = asked.copy(game = shown.firstOrNull { it.played == asked.game?.played })
        val since = when (choice.period) {
            RankingPeriod.ALWAYS -> null
            RankingPeriod.THIS_YEAR -> Dates.startOfYear(timeSource.now())
        }
        RankingUiMapper.map(
            ranking = PlayerRanking.of(games, choice.sort, choice.game?.played, since),
            players = playerRows(players, gameCounts = emptyMap()),
            choice = choice,
            games = shown,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), RankingUiState())

    /** Null : tous les jeux. */
    fun selectGame(game: ShownGame?) = choice.update { it.copy(game = game) }

    fun selectPeriod(period: RankingPeriod) = choice.update { it.copy(period = period) }

    fun selectSort(sort: RankingSort) = choice.update { it.copy(sort = sort) }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
