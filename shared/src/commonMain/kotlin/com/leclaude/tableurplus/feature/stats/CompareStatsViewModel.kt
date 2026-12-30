package com.leclaude.tableurplus.feature.stats

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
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

    /** Null : le jeu de la partie, tant que rien d'autre n'est choisi. */
    private val choice = MutableStateFlow<Choice?>(null)

    /** Jeu de la partie et statistiques de chacun de ses joueurs ; null si elle n'existe plus. */
    private val stats = allGamesRepository.observeGames().map { games ->
        games.firstOrNull { it.type == game.type && it.id == gameId }
            ?.let { saved ->
                val shown = GameSummaries.of(listOf(saved)).single().game
                shown.key to saved.allPlayers.associateWith { GameStatsUi.ofAll(it, games) }
            }
    }

    val uiState: StateFlow<CompareStatsUiState> =
        combine(playerRepository.observePlayers(), stats, choice) { players, found, choice ->
            if (found == null) {
                CompareStatsUiState(loading = false, found = false)
            } else {
                val (own, stats) = found
                val rows = playerRows(players.filter { it.id in stats }, gameCounts = emptyMap())
                CompareStatsUiMapper.map(
                    rows.map { it to stats.getValue(it.id) },
                    if (choice == null) own else choice.key,
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CompareStatsUiState())

    /** Null : tous les jeux. */
    fun select(game: ShownGame?) {
        choice.value = Choice(game?.key)
    }

    /** Jeu choisi par son [ShownGame.key] ; null : tous. */
    private data class Choice(val key: String?)

    companion object {
        /** Noms des arguments de navigation (propriétés de la destination). */
        const val GAME = "game"
        const val GAME_ID = "gameId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
