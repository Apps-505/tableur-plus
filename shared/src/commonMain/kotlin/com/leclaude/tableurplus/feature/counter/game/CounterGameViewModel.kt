package com.leclaude.tableurplus.feature.counter.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.launchAction
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.GameRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.Long

class CounterGameViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    private val gameRepository: GameRepository,
    private val counterRepository: CounterRepository,
    private val errors: ActionErrors,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }

    private val endRequest = MutableStateFlow<CounterEndRequest?>(null)

    /** Copie à ouvrir après une duplication ; remise à null par [onNavigated]. */
    private val _openCopy = MutableStateFlow<Long?>(null)
    val openCopy: StateFlow<Long?> = _openCopy.asStateFlow()

    val uiState: StateFlow<CounterGameUiState> =
        combine(
            counterRepository.observeGame(gameId),
            playerRepository.observePlayers(),
            endRequest,
        ) { game, players, request ->
            CounterGameUiState(
                loading = false,
                game = game?.let { CounterGameUiMapper.map(it, players) },
                endRequest = request,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CounterGameUiState())

    /** Supprime la partie ; sa disparition ferme l'écran. */
    fun deleteGame() {
        launchAction(errors) { gameRepository.deleteGame(gameId) }
    }

    fun finishGame() {
        launchAction(errors) { counterRepository.finishGame(gameId) }
    }

    /** Rouvre la partie terminée ; fin déjà atteinte : il faut d'abord la remplacer. */
    fun resume() = request(CounterEndAction.RESUME)

    /** Copie la partie ; fin déjà atteinte : il faut d'abord la remplacer. */
    fun duplicate() = request(CounterEndAction.DUPLICATE)

    fun confirmEnd(end: CounterEnd) {
        val request = endRequest.value ?: return
        endRequest.value = null
        launchAction(errors) { reopen(request.action, end) }
    }

    fun dismissEnd() {
        endRequest.value = null
    }

    fun onNavigated() {
        _openCopy.value = null
    }

    private fun request(action: CounterEndAction) {
        launchAction(errors) {
            val game = counterRepository.observeGame(gameId).first() ?: return@launchAction
            val request = CounterEndRequest.of(game, action)
            if (request == null) reopen(action, end = null) else endRequest.value = request
        }
    }

    private suspend fun reopen(action: CounterEndAction, end: CounterEnd?) = when (action) {
        CounterEndAction.RESUME -> counterRepository.resumeGame(gameId, end)
        CounterEndAction.DUPLICATE -> _openCopy.value = counterRepository.duplicateGame(gameId, end)
    }

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val GAME_ID = "gameId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
