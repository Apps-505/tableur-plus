package com.leclaude.tableurplus.feature.skullking.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.launchAction
import com.leclaude.tableurplus.domain.repository.GameRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SkullKingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class SkullKingGameViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    private val gameRepository: GameRepository,
    private val skullKingRepository: SkullKingRepository,
    private val errors: ActionErrors,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }

    /** Copie à ouvrir après une duplication ; remise à null par [onNavigated]. */
    private val _openCopy = MutableStateFlow<Long?>(null)
    val openCopy: StateFlow<Long?> = _openCopy.asStateFlow()

    val uiState: StateFlow<SkullKingGameUiState> =
        combine(skullKingRepository.observeGame(gameId), playerRepository.observePlayers()) { game, players ->
            SkullKingGameUiState(loading = false, game = game?.let { SkullKingGameUiMapper.map(it, players) })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SkullKingGameUiState())

    /** Supprime la partie ; sa disparition ferme l'écran. */
    fun deleteGame() {
        launchAction(errors) { gameRepository.deleteGame(gameId) }
    }

    fun finishGame() {
        launchAction(errors) { skullKingRepository.finishGame(gameId) }
    }

    /** Rouvre la partie terminée ; toutes ses manches jouées, elle en gagne une : c'est aussi le départage. */
    fun resume() {
        launchAction(errors) { skullKingRepository.resumeGame(gameId) }
    }

    fun duplicate() {
        launchAction(errors) { _openCopy.value = skullKingRepository.duplicateGame(gameId) }
    }

    fun onNavigated() {
        _openCopy.value = null
    }

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val GAME_ID = "gameId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
