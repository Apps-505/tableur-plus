package com.leclaude.tableurplus.feature.stats

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.feature.players.playerRows
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownGame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.Long
import kotlin.String
import kotlin.collections.List

/** Statistiques comparées de tous les joueurs d'une partie, même partis en cours ; d'abord à son jeu. */
class CompareStatsViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    allGamesRepository: AllGamesRepository,
) : ViewModel() {

    private val game = PlayableGame.valueOf(requireNotNull(savedStateHandle.get<String>(GAME)) { "game manquant" })
    private val gameId = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }

    private val selected = MutableStateFlow<ShownGame?>(game)

    /** Statistiques de chaque joueur de la partie ; null si elle n'existe plus. */
    private val stats = allGamesRepository.observeGames().map { games ->
        games.firstOrNull { it.type == game.type && it.id == gameId }
            ?.allPlayers
            ?.associateWith { GameStatsUi.ofAll(it, games) }
    }

    val uiState: StateFlow<CompareStatsUiState> =
        combine(playerRepository.observePlayers(), stats, selected) { players, stats, selected ->
            if (stats == null) {
                CompareStatsUiState(loading = false, found = false)
            } else {
                val rows = playerRows(players.filter { it.id in stats }, gameCounts = emptyMap())
                CompareStatsUiMapper.map(rows.map { it to stats.getValue(it.id) }, selected)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CompareStatsUiState())

    /** Null : tous les jeux. */
    fun select(game: ShownGame?) {
        selected.value = game
    }

    companion object {
        /** Noms des arguments de navigation (propriétés de la destination). */
        const val GAME = "game"
        const val GAME_ID = "gameId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
