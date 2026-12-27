package com.leclaude.tableurplus.feature.backup

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.backup.AUTO_BACKUP_FILE_NAME
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.backup_auto_text
import com.leclaude.tableurplus.resources.backup_auto_title
import com.leclaude.tableurplus.resources.backup_choose_file
import com.leclaude.tableurplus.resources.backup_choose_other
import com.leclaude.tableurplus.resources.backup_failed_text
import com.leclaude.tableurplus.resources.backup_failed_title
import com.leclaude.tableurplus.resources.backup_later
import com.leclaude.tableurplus.resources.backup_permission
import com.leclaude.tableurplus.resources.backup_permission_text
import com.leclaude.tableurplus.resources.backup_saved
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Sauvegarde de fin de partie, présente sur tous les écrans : fenêtres, et confirmation brève dans [snackbar]. */
@Composable
fun EndOfGameBackupHost(snackbar: SnackbarHostState, viewModel: EndOfGameBackupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val launchers = rememberBackupLaunchers(onAutoFile = viewModel::onAutoFile)
    val savedText = stringResource(Res.string.backup_saved)
    LaunchedEffect(state.saved) {
        if (state.saved) {
            snackbar.showSnackbar(savedText)
            viewModel.savedShown()
        }
    }
    state.prompt?.let {
        EndOfGamePromptDialog(
            prompt = it,
            onConfirm = {
                when (it) {
                    EndOfGamePrompt.PERMISSION -> launchers.authorizeAutoFile(viewModel::onPermission)

                    EndOfGamePrompt.CHOOSE_FILE, EndOfGamePrompt.FAILED ->
                        launchers.chooseAutoFile(AUTO_BACKUP_FILE_NAME)
                }
            },
            onDismiss = viewModel::dismiss,
        )
    }
}

@Composable
fun EndOfGamePromptDialog(prompt: EndOfGamePrompt, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val (title, text, action) = when (prompt) {
        EndOfGamePrompt.CHOOSE_FILE ->
            Triple(Res.string.backup_auto_title, Res.string.backup_auto_text, Res.string.backup_choose_file)

        EndOfGamePrompt.FAILED ->
            Triple(Res.string.backup_failed_title, Res.string.backup_failed_text, Res.string.backup_choose_other)

        EndOfGamePrompt.PERMISSION ->
            Triple(Res.string.backup_auto_title, Res.string.backup_permission_text, Res.string.backup_permission)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(action)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.backup_later)) } },
    )
}
