package com.leclaude.tableurplus.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.core.launchAction
import com.leclaude.tableurplus.domain.backup.BackupException
import com.leclaude.tableurplus.domain.backup.BackupFileException
import com.leclaude.tableurplus.domain.backup.BackupFileStore
import com.leclaude.tableurplus.domain.backup.BackupReminder
import com.leclaude.tableurplus.domain.backup.BackupReminder.GameDates
import com.leclaude.tableurplus.domain.backup.BackupRepository
import com.leclaude.tableurplus.domain.backup.CheckedBackup
import com.leclaude.tableurplus.domain.backup.ImportMode
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Suppress("LongParameterList") // Les parties de chaque jeu, les joueurs, les réglages et les fichiers.
class BackupViewModel(
    papayooRepository: PapayooRepository,
    skyjoRepository: SkyjoRepository,
    playerRepository: PlayerRepository,
    private val backupRepository: BackupRepository,
    private val settingsRepository: SettingsRepository,
    private val exporter: BackupExporter,
    private val files: BackupFileStore,
    private val errors: ActionErrors,
    private val timeSource: TimeSource,
) : ViewModel() {

    private val local = MutableStateFlow(BackupUiState())

    private val games = combine(papayooRepository.observeGames(), skyjoRepository.observeGames()) { papayoo, skyjo ->
        papayoo.map { GameDates(it.createdAt, maxOf(it.lastActivityAt, it.finish?.at ?: 0)) } +
            skyjo.map { GameDates(it.createdAt, maxOf(it.lastActivityAt, it.finish?.at ?: 0)) }
    }

    /** Nom du fichier automatique, relu seulement quand le fichier change. */
    private val autoFileName = settingsRepository.observeBackup()
        .map { it.autoBackupUri }
        .distinctUntilChanged()
        .map { uri -> uri?.let { files.displayName(it) } }

    val uiState: StateFlow<BackupUiState> = combine(
        settingsRepository.observeBackup(),
        autoFileName,
        games,
        playerRepository.observePlayers(),
        local,
    ) { settings, fileName, games, players, state ->
        val now = timeSource.now()
        state.copy(
            now = now,
            reminder = BackupReminder.check(now, settings, games, files.canAutoSave),
            restoreOffer = !settings.restoreOfferDone && players.isEmpty(),
            autoBackup = settings.autoBackupUri?.let { AutoBackupUi(fileName, settings.autoBackupAt) },
            canAutoSave = files.canAutoSave,
            lastBackupAt = settings.lastBackupAt,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), BackupUiState())

    fun suggestedFileName(): String = exporter.suggestedFileName()

    fun exportTo(uri: String) = work { save { exporter.writeTo(uri, automatic = false) } }

    /** Fichier de la sauvegarde automatique choisi dans les réglages : une sauvegarde y est écrite tout de suite. */
    fun setAutoFile(uri: String) = work {
        settingsRepository.setAutoBackupFile(uri)
        save { exporter.writeTo(uri, automatic = true) }
    }

    @Suppress("SwallowedException") // L'erreur est montrée par un message.
    fun share() = work {
        try {
            val uri = exporter.share()
            local.update { it.copy(shareUri = uri) }
        } catch (e: BackupFileException) {
            show(BackupMessage.SaveFailed)
        }
    }

    fun onShared() = local.update { it.copy(shareUri = null) }

    /** Lit et vérifie le fichier. S'il y a déjà des données, demande s'il faut fusionner ou remplacer. */
    @Suppress("SwallowedException") // L'erreur est montrée par un message.
    fun importFrom(uri: String) = work {
        try {
            val backup = backupRepository.check(files.read(uri))
            if (backupRepository.hasData()) {
                local.update { it.copy(importRequest = backup) }
            } else {
                runImport(backup, ImportMode.MERGE)
            }
        } catch (e: BackupException) {
            show(BackupMessage.ImportFailed(e.error))
        } catch (e: BackupFileException) {
            show(BackupMessage.ImportFailed(null))
        }
    }

    /** Réponse à la fenêtre d'import ; [mode] null : import abandonné. */
    fun answerImport(mode: ImportMode?) {
        val backup = local.value.importRequest ?: return
        local.update { it.copy(importRequest = null) }
        if (mode != null) work { runImport(backup, mode) }
    }

    fun snoozeReminder() {
        launchAction(errors) { settingsRepository.snoozeBackupReminder(BackupReminder.snoozeUntil(timeSource.now())) }
    }

    /** « Commencer sans » : la proposition de restauration ne revient plus. */
    fun startWithoutRestore() {
        launchAction(errors) { settingsRepository.setRestoreOfferDone() }
    }

    fun messageShown() = local.update { it.copy(message = null) }

    private suspend fun runImport(backup: CheckedBackup, mode: ImportMode) {
        val result = backupRepository.import(backup, mode)
        settingsRepository.setRestoreOfferDone()
        show(BackupMessage.Imported(result))
    }

    @Suppress("SwallowedException") // L'erreur est montrée par un message.
    private suspend fun save(write: suspend () -> Unit) = show(
        try {
            write()
            BackupMessage.Saved
        } catch (e: BackupFileException) {
            BackupMessage.SaveFailed
        },
    )

    private fun show(message: BackupMessage) = local.update { it.copy(message = message) }

    /** Une opération à la fois ; `busy` pendant qu'elle tourne. */
    private fun work(block: suspend () -> Unit) {
        if (local.value.busy) return
        local.update { it.copy(busy = true) }
        viewModelScope.launch {
            errors.guard(block)
            local.update { it.copy(busy = false) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
