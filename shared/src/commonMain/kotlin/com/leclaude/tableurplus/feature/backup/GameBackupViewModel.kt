package com.leclaude.tableurplus.feature.backup

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.domain.backup.BackupFileException
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.Long
import kotlin.Suppress

/** Sauvegarde proposée dans une partie terminée. [lastBackupAt] : null si aucune n'a été faite. */
data class GameBackupUiState(
    val now: Long,
    val lastBackupAt: Long?,
    val saved: Boolean = false,
    val failed: Boolean = false,
)

/**
 * Navigateurs sans sauvegarde automatique (Safari, Firefox) : propose d'enregistrer une sauvegarde dans une partie
 * terminée que la dernière sauvegarde ne contient pas (docs/REGLES.md, § 8).
 */
class GameBackupViewModel(
    savedStateHandle: SavedStateHandle,
    papayooRepository: PapayooRepository,
    skyjoRepository: SkyjoRepository,
    settingsRepository: SettingsRepository,
    private val exporter: BackupExporter,
    timeSource: TimeSource,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }

    /** Résultat du dernier appui, pendant que l'écran reste ouvert ; null : pas encore d'appui. */
    private val result = MutableStateFlow<Boolean?>(null)

    /** Fin ou dernier changement de la partie ; null tant qu'elle est en cours. */
    private val finishedAt = combine(
        papayooRepository.observeGames(),
        skyjoRepository.observeGames(),
    ) { papayoo, skyjo ->
        papayoo.find { it.id == gameId }?.run { finish?.let { maxOf(it.at, lastActivityAt) } }
            ?: skyjo.find { it.id == gameId }?.run { finish?.let { maxOf(it.at, lastActivityAt) } }
    }

    val uiState: StateFlow<GameBackupUiState?> =
        combine(settingsRepository.observeBackup(), finishedAt, result) { settings, finishedAt, result ->
            val last = settings.lastBackupAt
            val missing = finishedAt != null && finishedAt > (last ?: 0)
            when {
                exporter.canAutoSave || finishedAt == null -> null
                missing -> GameBackupUiState(timeSource.now(), last, failed = result == false)
                result == true -> GameBackupUiState(timeSource.now(), last, saved = true)
                else -> null
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun suggestedFileName(): String = exporter.suggestedFileName()

    @Suppress("SwallowedException") // L'erreur est montrée dans la ligne.
    fun saveTo(uri: String) {
        viewModelScope.launch {
            result.value = try {
                exporter.writeTo(uri, automatic = false)
                true
            } catch (e: BackupFileException) {
                false
            }
        }
    }

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val GAME_ID = "gameId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
