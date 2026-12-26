package com.leclaude.tableurplus.feature.papayoo.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.data.repository.GameRepository
import com.leclaude.tableurplus.data.repository.PapayooRepository
import com.leclaude.tableurplus.data.repository.PlayerRepository
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetAction
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.Boolean
import kotlin.Int
import kotlin.Long

class PapayooGameViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    private val gameRepository: GameRepository,
    private val papayooRepository: PapayooRepository,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }

    private val targetRequest = MutableStateFlow<PapayooTargetRequest?>(null)

    /** Copie à ouvrir après une duplication ; remise à null par [onNavigated]. */
    private val _openCopy = MutableStateFlow<Long?>(null)
    val openCopy: StateFlow<Long?> = _openCopy.asStateFlow()

    val uiState: StateFlow<PapayooGameUiState> =
        combine(
            papayooRepository.observeGame(gameId),
            playerRepository.observePlayers(),
            targetRequest,
        ) { game, players, request ->
            PapayooGameUiState(
                loading = false,
                game = game?.let { PapayooGameUiMapper.map(it, players) },
                targetRequest = request,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PapayooGameUiState())

    /** Partie supprimée : l'écran se ferme. */
    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    fun deleteGame() {
        viewModelScope.launch {
            gameRepository.deleteGame(gameId)
            _deleted.value = true
        }
    }

    fun finishGame() {
        viewModelScope.launch { papayooRepository.finishGame(gameId) }
    }

    fun deleteLastRound() {
        viewModelScope.launch { papayooRepository.deleteLastRound(gameId) }
    }

    /** Rouvre la partie terminée, qui reste affichée ; cible atteinte : il faut d'abord en choisir une autre. */
    fun resume() {
        val game = uiState.value.game?.takeIf { it.finished } ?: return
        if (game.targetReached) {
            targetRequest.value = request(game, PapayooTargetAction.RESUME)
        } else {
            viewModelScope.launch { papayooRepository.resumeGame(gameId) }
        }
    }

    /** La cible de la copie est toujours demandée. */
    fun duplicate() {
        targetRequest.value = uiState.value.game?.let { request(it, PapayooTargetAction.DUPLICATE) }
    }

    fun confirmTarget(target: Int) {
        val request = targetRequest.value ?: return
        targetRequest.value = null
        viewModelScope.launch {
            when (request.action) {
                PapayooTargetAction.RESUME -> papayooRepository.resumeGame(gameId, target)
                PapayooTargetAction.DUPLICATE -> _openCopy.value = papayooRepository.duplicateGame(gameId, target)
            }
        }
    }

    fun dismissTarget() {
        targetRequest.value = null
    }

    fun onNavigated() {
        _openCopy.value = null
    }

    private fun request(game: PapayooGameUi, action: PapayooTargetAction) =
        PapayooTargetRequest(gameId, action, game.target, game.minimumTarget)

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val GAME_ID = "gameId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
