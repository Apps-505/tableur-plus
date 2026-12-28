package com.leclaude.tableurplus.feature.players

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.stats.PlayerRanking
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import com.leclaude.tableurplus.feature.ranking.RankingChoice
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.String

/** Liste des joueurs, avec la fenêtre de création ou de modification ouverte. */
class PlayersViewModel(private val playerRepository: PlayerRepository, allGamesRepository: AllGamesRepository) :
    ViewModel() {

    private data class EditorState(val editor: PlayerEditor? = null, val nameError: NameError? = null)

    /** [leaders] : premiers du classement tel qu'il s'ouvre ; null sans aucune partie terminée. */
    private data class Results(val wins: Map<PlayerId, Int>, val leaders: Set<PlayerId>?)

    private val editorState = MutableStateFlow(EditorState())
    private var saving: Job? = null

    val uiState: StateFlow<PlayersUiState> = combine(
        playerRepository.observePlayers(),
        playerRepository.observeGameCounts(),
        allGamesRepository.observeGames().map(::results),
        editorState,
    ) { players, counts, results, editor ->
        PlayersUiState(
            loading = false,
            players = playerRows(players, counts, results.wins),
            editor = editor.editor,
            nameError = editor.nameError,
            rankingLeaders = results.leaders?.let { leaders ->
                players.filter { it.id in leaders }.map { it.name }
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PlayersUiState())

    fun openEditor(editor: PlayerEditor) {
        editorState.value = EditorState(editor)
    }

    fun closeEditor() {
        editorState.value = EditorState()
    }

    fun addPlayer(name: String, icon: String) = save { playerRepository.addPlayer(name, icon) }

    fun updatePlayer(playerId: PlayerId, name: String, icon: String) =
        save { playerRepository.updatePlayer(playerId, name, icon) }

    fun deletePlayer(playerId: PlayerId) = save { Result.success(playerRepository.deletePlayer(playerId)) }

    /** Ferme la fenêtre, ou y affiche l'erreur. Un second appui pendant l'enregistrement est ignoré. */
    private fun save(action: suspend () -> Result<*>) {
        if (saving?.isActive == true) return
        saving = viewModelScope.launch {
            val error = saveName(action)
            if (error == null) closeEditor() else editorState.value = editorState.value.copy(nameError = error)
        }
    }

    private fun results(games: List<SavedGame>): Results {
        val finished = GameSummaries.of(games).filter { it.finished }
        return Results(
            wins = finished.flatMap { it.winners }.groupingBy { it }.eachCount(),
            leaders = PlayerRanking.of(games, RankingChoice().sort).leaders.takeIf { finished.isNotEmpty() },
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
