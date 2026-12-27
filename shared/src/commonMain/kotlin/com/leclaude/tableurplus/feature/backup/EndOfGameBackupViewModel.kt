package com.leclaude.tableurplus.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.launchAction
import com.leclaude.tableurplus.domain.backup.BackupFileException
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.settings.SettingsRepository
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import com.leclaude.tableurplus.feature.gamelist.GameSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Fenêtre de la sauvegarde de fin de partie. */
enum class EndOfGamePrompt {
    /** Première fin de partie : choisir le fichier de la sauvegarde automatique. */
    CHOOSE_FILE,

    /** Écriture impossible : choisir un autre fichier. */
    FAILED,

    /** Navigateur rouvert : autoriser de nouveau l'écriture dans le fichier. */
    PERMISSION,
}

/** [saved] : une sauvegarde vient d'être enregistrée (confirmation brève). */
data class EndOfGameUiState(val prompt: EndOfGamePrompt? = null, val saved: Boolean = false)

/**
 * Sauvegarde complète à chaque fin de partie, dans le fichier automatique (docs/REGLES.md, § 8). Sans effet dans un
 * navigateur qui ne la permet pas : voir [GameBackupViewModel].
 */
class EndOfGameBackupViewModel(
    papayooRepository: PapayooRepository,
    skyjoRepository: SkyjoRepository,
    private val settingsRepository: SettingsRepository,
    private val exporter: BackupExporter,
    private val errors: ActionErrors,
) : ViewModel() {

    private val state = MutableStateFlow(EndOfGameUiState())
    val uiState: StateFlow<EndOfGameUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(papayooRepository.observeGames(), skyjoRepository.observeGames(), GameSummaries::of)
                .gameEnds()
                .collect { errors.guard { onGameFinished() } }
        }
    }

    /**
     * Émet quand une partie qui était en cours est terminée. Une partie importée déjà terminée n'en fait pas partie.
     * La base n'envoie les parties qu'une fois la manche enregistrée : la sauvegarde la contient toujours.
     */
    private fun Flow<List<GameSummary>>.gameEnds(): Flow<Unit> = flow {
        var running = emptySet<Long>()
        collect { games ->
            if (games.any { it.finished && it.id in running }) emit(Unit)
            running = games.filterNot { it.finished }.map { it.id }.toSet()
        }
    }

    private suspend fun onGameFinished() {
        if (!exporter.canAutoSave) return
        val file = settingsRepository.observeBackup().first().autoBackupUri
        if (file == null) show(EndOfGamePrompt.CHOOSE_FILE) else write(file)
    }

    /** Fichier choisi : gardé pour les prochaines parties, puis écrit. */
    fun onAutoFile(uri: String) {
        show(null)
        launchAction(errors) {
            settingsRepository.setAutoBackupFile(uri)
            write(uri)
        }
    }

    /** Réponse du navigateur ; un refus laisse la question à la fin de partie suivante. */
    fun onPermission(granted: Boolean) {
        show(null)
        if (granted) viewModelScope.launch { onGameFinished() }
    }

    /** « Plus tard », ou fenêtre refermée. */
    fun dismiss() = show(null)

    fun savedShown() = state.update { it.copy(saved = false) }

    @Suppress("SwallowedException") // L'erreur est montrée par une fenêtre.
    private suspend fun write(uri: String) {
        try {
            exporter.writeTo(uri, automatic = true)
            state.update { it.copy(saved = true) }
        } catch (e: BackupFileException) {
            show(if (e.permissionNeeded) EndOfGamePrompt.PERMISSION else EndOfGamePrompt.FAILED)
        }
    }

    private fun show(prompt: EndOfGamePrompt?) = state.update { it.copy(prompt = prompt) }
}
