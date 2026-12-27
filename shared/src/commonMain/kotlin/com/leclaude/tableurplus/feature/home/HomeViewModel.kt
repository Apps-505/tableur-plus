package com.leclaude.tableurplus.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
    papayooRepository: PapayooRepository,
    skyjoRepository: SkyjoRepository,
    playerRepository: PlayerRepository,
    seriesRepository: SeriesRepository,
    timeSource: TimeSource,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> =
        combine(
            papayooRepository.observeGames(),
            skyjoRepository.observeGames(),
            playerRepository.observePlayers(),
            seriesRepository.observeSeries(),
        ) { papayoo, skyjo, players, series ->
            HomeUiMapper.map(papayoo, skyjo, players, timeSource.now(), series)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HomeUiState())

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
