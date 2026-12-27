package com.leclaude.tableurplus.feature.series

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Séries de la partie ouverte, quel que soit son jeu. */
class GameSeriesViewModel(
    savedStateHandle: SavedStateHandle,
    allGamesRepository: AllGamesRepository,
    seriesRepository: SeriesRepository,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }

    val places: StateFlow<List<SeriesPlaceUi>> =
        combine(seriesRepository.observeSeries(), allGamesRepository.observeGames()) { series, games ->
            SeriesPlaces.of(gameId, series, GameSummaries.of(games))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val GAME_ID = "gameId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
