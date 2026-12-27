package com.leclaude.tableurplus.feature.backup

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_save
import com.leclaude.tableurplus.resources.backup_auto_last
import com.leclaude.tableurplus.resources.backup_game
import com.leclaude.tableurplus.resources.backup_none
import com.leclaude.tableurplus.resources.backup_save_failed
import com.leclaude.tableurplus.resources.backup_saved
import com.leclaude.tableurplus.resources.ic_check
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.CardLine
import com.leclaude.tableurplus.ui.format.relativeDateInSentence
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Sauvegarde proposée sous l'annonce du gagnant, si le navigateur ne permet pas la sauvegarde automatique. */
@Composable
internal fun GameBackup(viewModel: GameBackupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val launchers = rememberBackupLaunchers(onExportFile = viewModel::saveTo)
    state?.let { GameBackupLine(it, onSave = { launchers.export(viewModel.suggestedFileName()) }) }
}

@Composable
fun GameBackupLine(state: GameBackupUiState, onSave: () -> Unit) {
    val last = state.lastBackupAt
        ?.let { stringResource(Res.string.backup_auto_last, relativeDateInSentence(it, state.now)) }
        ?: stringResource(Res.string.backup_none)
    CardLine(
        title = stringResource(if (state.saved) Res.string.backup_saved else Res.string.backup_game),
        detail = if (state.failed) stringResource(Res.string.backup_save_failed) else last,
    ) {
        if (state.saved) {
            Icon(
                painter = painterResource(Res.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        } else {
            ActionButton(stringResource(Res.string.action_save), onSave)
        }
    }
}
