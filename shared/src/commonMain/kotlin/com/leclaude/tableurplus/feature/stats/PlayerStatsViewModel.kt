package com.leclaude.tableurplus.feature.stats

import androidx.compose.ui.semantics.selected
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.stats.PapayooPlayerStats
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.skyjo.stats.SkyjoPlayerStats
import com.leclaude.tableurplus.feature.players.playerRows
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.Long

class PlayerStatsViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    papayooRepository: PapayooRepository,
    skyjoRepository: SkyjoRepository,
    timeSource: TimeSource,
) : ViewModel() {

    private val playerId = PlayerId(requireNotNull(savedStateHandle.get<Long>(PLAYER_ID)) { "playerId manquant" })

    private val selected = MutableStateFlow(StatsArguments.selected(savedStateHandle))

    private val stats = combine(papayooRepository.observeGames(), skyjoRepository.observeGames()) { papayoo, skyjo ->
        listOf(
            GameStatsUi.Papayoo(PapayooPlayerStats.of(playerId, papayoo)),
            GameStatsUi.Skyjo(SkyjoPlayerStats.of(playerId, skyjo)),
        )
    }

    val uiState: StateFlow<PlayerStatsUiState> =
        combine(
            playerRepository.observePlayers(),
            playerRepository.observeGameCounts(),
            stats,
            selected,
        ) { players, counts, stats, selected ->
            playerRows(players.filter { it.id == playerId }, counts).firstOrNull()
                ?.let { PlayerStatsUiMapper.map(it, stats, selected, timeSource.now()) }
                ?: PlayerStatsUiState(loading = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PlayerStatsUiState())

    /** Null : tous les jeux. */
    fun select(game: PlayableGame?) {
        selected.value = game
    }

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val PLAYER_ID = "playerId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
