package com.leclaude.tableurplus.feature.players

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.data.repository.PlayerNameError
import com.leclaude.tableurplus.data.repository.PlayerRepository
import com.leclaude.tableurplus.domain.model.PlayerId
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Liste des joueurs, avec la fenêtre de création ou de modification ouverte. */
class PlayersViewModel(private val playerRepository: PlayerRepository) : ViewModel() {

    private data class EditorState(val editor: PlayerEditor? = null, val nameError: NameError? = null)

    private val editorState = MutableStateFlow(EditorState())
    private var saving: Job? = null

    val uiState: StateFlow<PlayersUiState> = combine(
        playerRepository.observePlayers(),
        playerRepository.observeGameCounts(),
        editorState,
    ) { players, counts, editor ->
        PlayersUiState(loading = false, playerRows(players, counts), editor.editor, editor.nameError)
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
                .onFailure { error ->
                    editorState.value =
                        editorState.value.copy(nameError = (error as? PlayerNameError)?.toUi() ?: throw error)
                }
        }
    }

    private fun PlayerNameError.toUi(): NameError = when (this) {
        is PlayerNameError.Blank -> NameError.Blank
        is PlayerNameError.AlreadyUsed -> NameError.Taken(name)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
