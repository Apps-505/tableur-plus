package com.leclaude.tableurplus.feature.series

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Séries de la partie ouverte, quel que soit son jeu. */
class GameSeriesViewModel(
    savedStateHandle: SavedStateHandle,
    papayooRepository: PapayooRepository,
    skyjoRepository: SkyjoRepository,
    seriesRepository: SeriesRepository,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }

    val places: StateFlow<List<SeriesPlaceUi>> =
        combine(
            seriesRepository.observeSeries(),
            papayooRepository.observeGames(),
            skyjoRepository.observeGames(),
        ) { series, papayoo, skyjo -> SeriesPlaces.of(gameId, series, GameSummaries.of(papayoo, skyjo)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val GAME_ID = "gameId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
