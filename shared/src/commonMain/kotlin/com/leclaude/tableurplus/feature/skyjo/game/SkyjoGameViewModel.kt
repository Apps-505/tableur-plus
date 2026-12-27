package com.leclaude.tableurplus.feature.skyjo.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.launchAction
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.GameRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.Boolean
import kotlin.Long

class SkyjoGameViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    private val gameRepository: GameRepository,
    private val skyjoRepository: SkyjoRepository,
    private val errors: ActionErrors,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }

    private val endRequest = MutableStateFlow<SkyjoEndRequest?>(null)

    /** Copie à ouvrir après une duplication ; remise à null par [onNavigated]. */
    private val _openCopy = MutableStateFlow<Long?>(null)
    val openCopy: StateFlow<Long?> = _openCopy.asStateFlow()

    val uiState: StateFlow<SkyjoGameUiState> =
        combine(
            skyjoRepository.observeGame(gameId),
            playerRepository.observePlayers(),
            endRequest,
        ) { game, players, request ->
            SkyjoGameUiState(
                loading = false,
                game = game?.let { SkyjoGameUiMapper.map(it, players) },
                endRequest = request,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SkyjoGameUiState())

    /** Partie supprimée : l'écran se ferme. */
    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    fun deleteGame() {
        launchAction(errors) {
            gameRepository.deleteGame(gameId)
            _deleted.value = true
        }
    }

    fun finishGame() {
        launchAction(errors) { skyjoRepository.finishGame(gameId) }
    }

    fun deleteLastRound() {
        launchAction(errors) { skyjoRepository.deleteLastRound(gameId) }
    }

    fun setKitUsed(player: PlayerId, used: Boolean) {
        launchAction(errors) { skyjoRepository.setKitUsed(gameId, player, used) }
    }

    /** Rouvre la partie terminée ; fin déjà atteinte : il faut d'abord la repousser. */
    fun resume() = request(SkyjoEndAction.RESUME)

    /** Copie la partie ; fin déjà atteinte : il faut d'abord la repousser. */
    fun duplicate() = request(SkyjoEndAction.DUPLICATE)

    fun confirmEnd(end: SkyjoGameEnd) {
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

    private fun request(action: SkyjoEndAction) {
        launchAction(errors) {
            val game = skyjoRepository.observeGame(gameId).first() ?: return@launchAction
            val request = SkyjoEndRequest.of(game, action)
            if (request == null) reopen(action, end = null) else endRequest.value = request
        }
    }

    private suspend fun reopen(action: SkyjoEndAction, end: SkyjoGameEnd?) = when (action) {
        SkyjoEndAction.RESUME -> skyjoRepository.resumeGame(gameId, end)
        SkyjoEndAction.DUPLICATE -> _openCopy.value = skyjoRepository.duplicateGame(gameId, end)
    }

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val GAME_ID = "gameId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
