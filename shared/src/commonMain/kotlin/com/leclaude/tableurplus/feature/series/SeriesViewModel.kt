package com.leclaude.tableurplus.feature.series

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SeriesNameError
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import com.leclaude.tableurplus.feature.players.NameError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Suppress("TooManyFunctions") // Une fonction par geste de l'écran.
class SeriesViewModel(
    savedStateHandle: SavedStateHandle,
    papayooRepository: PapayooRepository,
    skyjoRepository: SkyjoRepository,
    playerRepository: PlayerRepository,
    private val seriesRepository: SeriesRepository,
    timeSource: TimeSource,
) : ViewModel() {

    private val seriesId: Long = requireNotNull(savedStateHandle.get<Long>(SERIES_ID)) { "seriesId manquant" }

    private data class Editing(
        val picked: Set<Long>? = null,
        val renaming: Boolean = false,
        val nameError: NameError? = null,
    )

    private val editing = MutableStateFlow(Editing())

    val uiState: StateFlow<SeriesUiState> =
        combine(
            seriesRepository.observeSeries().map { all -> all.firstOrNull { it.id == seriesId } },
            combine(papayooRepository.observeGames(), skyjoRepository.observeGames(), GameSummaries::of),
            playerRepository.observePlayers(),
            editing,
        ) { series, games, players, editing ->
            SeriesUiState(
                loading = false,
                now = timeSource.now(),
                series = series?.let { SeriesUiMapper.map(it, games, players) },
                picked = editing.picked,
                renaming = editing.renaming,
                nameError = editing.nameError,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SeriesUiState())

    /** Ouvre ou ferme le volet « Ajouter des parties », sans rien de coché. */
    fun showPicker(show: Boolean) = editing.update { it.copy(picked = if (show) emptySet() else null) }

    fun togglePicked(gameId: Long) = editing.update { current ->
        current.copy(picked = current.picked?.let { if (gameId in it) it - gameId else it + gameId })
    }

    fun addPicked() {
        val picked = editing.value.picked ?: return
        showPicker(false)
        viewModelScope.launch { seriesRepository.addGames(seriesId, picked) }
    }

    fun removeGame(gameId: Long) {
        viewModelScope.launch { seriesRepository.removeGame(seriesId, gameId) }
    }

    fun showRename(show: Boolean) = editing.update { it.copy(renaming = show, nameError = null) }

    /** Nom refusé : la fenêtre reste ouverte avec le message. */
    fun rename(name: String) {
        viewModelScope.launch {
            seriesRepository.rename(seriesId, name)
                .onSuccess { showRename(false) }
                .onFailure { error ->
                    val shown = when (error) {
                        is SeriesNameError.Blank -> NameError.Blank
                        is SeriesNameError.AlreadyUsed -> NameError.Taken(error.name)
                        else -> throw error
                    }
                    editing.update { it.copy(nameError = shown) }
                }
        }
    }

    fun delete() {
        viewModelScope.launch { seriesRepository.delete(seriesId) }
    }

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val SERIES_ID = "seriesId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
