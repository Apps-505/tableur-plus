package com.leclaude.tableurplus.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.repository.PapayooRepository
import com.leclaude.tableurplus.data.repository.PlayerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(papayooRepository: PapayooRepository, playerRepository: PlayerRepository, timeSource: TimeSource) :
    ViewModel() {

    val uiState: StateFlow<HomeUiState> =
        combine(papayooRepository.observeGames(), playerRepository.observePlayers()) { games, players ->
            HomeUiMapper.map(games, players, timeSource.now())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HomeUiState())

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
