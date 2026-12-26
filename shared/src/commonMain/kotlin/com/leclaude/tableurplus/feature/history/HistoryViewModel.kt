package com.leclaude.tableurplus.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.repository.PapayooRepository
import com.leclaude.tableurplus.data.repository.PlayerRepository
import com.leclaude.tableurplus.data.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameLifecycle
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetAction
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetRequest
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoEndAction
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoEndRequest
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.Int
import kotlin.Long
import kotlin.String

class HistoryViewModel(
    private val papayooRepository: PapayooRepository,
    private val skyjoRepository: SkyjoRepository,
    playerRepository: PlayerRepository,
    timeSource: TimeSource,
) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter())
    private val copyRequest = MutableStateFlow(CopyRequest())

    /** Copie à ouvrir après une duplication ; remise à null par [onNavigated]. */
    private val _openCopy = MutableStateFlow<Pair<PlayableGame, Long>?>(null)
    val openCopy: StateFlow<Pair<PlayableGame, Long>?> = _openCopy.asStateFlow()

    val uiState: StateFlow<HistoryUiState> =
        combine(
            combine(papayooRepository.observeGames(), skyjoRepository.observeGames(), GameSummaries::of),
            playerRepository.observePlayers(),
            filter,
            copyRequest,
        ) { games, players, filter, request ->
            val now = timeSource.now()
            HistoryUiState(
                loading = false,
                now = now,
                filter = filter,
                hasGames = games.isNotEmpty(),
                months = HistoryUiMapper.map(games, players, filter, now),
                targetRequest = request.target,
                endRequest = request.end,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HistoryUiState())

    fun setQuery(query: String) = filter.update { it.copy(query = query) }

    /** Ne montre que [game] ; touché de nouveau, tous les jeux. */
    fun toggleGame(game: PlayableGame) = filter.update { it.copy(game = game.takeIf { _ -> it.game != game }) }

    fun setStatus(status: HistoryStatus) = filter.update { it.copy(status = status) }

    /** Papayoo : la cible de la copie est toujours demandée. Skyjo : seulement si la fin est déjà atteinte. */
    fun duplicate(game: PlayableGame, gameId: Long) {
        viewModelScope.launch {
            when (game) {
                PlayableGame.PAPAYOO -> papayooRepository.observeGame(gameId).first()?.let {
                    val minimum = PapayooGameLifecycle.minimumTarget(it.progress)
                    val request = PapayooTargetRequest(gameId, PapayooTargetAction.DUPLICATE, it.target, minimum)
                    copyRequest.value = CopyRequest(target = request)
                }

                PlayableGame.SKYJO -> skyjoRepository.observeGame(gameId).first()?.let {
                    val request = SkyjoEndRequest.of(it, SkyjoEndAction.DUPLICATE)
                    if (request ==
                        null
                    ) {
                        copySkyjo(gameId, end = null)
                    } else {
                        copyRequest.value = CopyRequest(end = request)
                    }
                }
            }
        }
    }

    fun confirmTarget(target: Int) {
        val request = copyRequest.value.target ?: return
        dismissCopy()
        viewModelScope.launch {
            _openCopy.value = PlayableGame.PAPAYOO to papayooRepository.duplicateGame(request.gameId, target)
        }
    }

    fun confirmEnd(end: SkyjoGameEnd) {
        val request = copyRequest.value.end ?: return
        dismissCopy()
        viewModelScope.launch { copySkyjo(request.gameId, end) }
    }

    fun dismissCopy() {
        copyRequest.value = CopyRequest()
    }

    fun onNavigated() {
        _openCopy.value = null
    }

    private suspend fun copySkyjo(gameId: Long, end: SkyjoGameEnd?) {
        _openCopy.value = PlayableGame.SKYJO to skyjoRepository.duplicateGame(gameId, end)
    }

    /** Question à poser avant de copier une partie, selon le jeu. */
    private data class CopyRequest(val target: PapayooTargetRequest? = null, val end: SkyjoEndRequest? = null)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
