package com.leclaude.tableurplus.feature.counter.editgame

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.trySave
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.feature.counter.game.CounterGameViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.Long

/** Écran « Modifier la partie » : la nouvelle fin reste locale jusqu'à l'enregistrement. */
class CounterEditGameViewModel(savedStateHandle: SavedStateHandle, private val counterRepository: CounterRepository) :
    ViewModel() {

    private val gameId: Long =
        requireNotNull(savedStateHandle.get<Long>(CounterGameViewModel.GAME_ID)) { "gameId manquant" }

    /** Lue une seule fois : la partie ne change pas pendant que l'écran est ouvert. */
    private var game: CounterSavedGame? = null

    private val _uiState = MutableStateFlow(CounterEditGameUiState())
    val uiState: StateFlow<CounterEditGameUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // Partie terminée : rien à modifier (l'écran de la partie ne propose pas de l'ouvrir).
            val current = counterRepository.observeGame(gameId).first()?.takeIf { !it.isFinished }
            game = current
            _uiState.update {
                it.copy(
                    loading = false,
                    edit = current?.let { game -> CounterEditGameUi.of(game, game.progress.setup.end) },
                )
            }
        }
    }

    fun setEnd(end: CounterEnd) {
        val current = game ?: return
        _uiState.update { it.copy(edit = CounterEditGameUi.of(current, end)) }
    }

    /** Enregistre la fin ; l'écran se ferme ensuite, ou garde le choix et prévient en cas d'échec. */
    fun save() {
        val state = uiState.value
        val edit = state.edit?.takeIf { it.canSave && !state.saving } ?: return
        _uiState.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            val saved = trySave { counterRepository.changeEnd(gameId, edit.end) }
            _uiState.update { it.copy(saving = false, saved = saved, saveFailed = !saved) }
        }
    }
}
