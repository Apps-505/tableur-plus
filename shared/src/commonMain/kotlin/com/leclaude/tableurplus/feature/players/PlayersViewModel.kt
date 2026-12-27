package com.leclaude.tableurplus.feature.players

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.String

/** Liste des joueurs, avec la fenêtre de création ou de modification ouverte. */
class PlayersViewModel(
    private val playerRepository: PlayerRepository,
    papayooRepository: PapayooRepository,
    skyjoRepository: SkyjoRepository,
) : ViewModel() {

    private data class EditorState(val editor: PlayerEditor? = null, val nameError: NameError? = null)

    private val editorState = MutableStateFlow(EditorState())
    private var saving: Job? = null

    val uiState: StateFlow<PlayersUiState> = combine(
        playerRepository.observePlayers(),
        playerRepository.observeGameCounts(),
        combine(papayooRepository.observeGames(), skyjoRepository.observeGames(), GameSummaries::of),
        editorState,
    ) { players, counts, games, editor ->
        val wins = games.filter { it.finished }.flatMap { it.winners }.groupingBy { it }.eachCount()
        PlayersUiState(loading = false, playerRows(players, counts, wins), editor.editor, editor.nameError)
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

    /** Ferme la fenêtre, ou y affiche le nom refusé. Un second appui pendant l'enregistrement est ignoré. */
    private fun save(action: suspend () -> Result<*>) {
        if (saving?.isActive == true) return
        saving = viewModelScope.launch {
            action()
                .onSuccess { closeEditor() }
                .onFailure { editorState.value = editorState.value.copy(nameError = nameErrorOf(it)) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
