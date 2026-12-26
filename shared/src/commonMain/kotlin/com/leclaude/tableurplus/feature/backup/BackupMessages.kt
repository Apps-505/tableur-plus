package com.leclaude.tableurplus.feature.backup

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.data.backup.BackupError
import com.leclaude.tableurplus.data.backup.BackupFile
import com.leclaude.tableurplus.data.backup.ImportMode
import com.leclaude.tableurplus.data.backup.ImportResult
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.backup_import_choice
import com.leclaude.tableurplus.resources.backup_import_invalid
import com.leclaude.tableurplus.resources.backup_import_newer
import com.leclaude.tableurplus.resources.backup_import_not_backup
import com.leclaude.tableurplus.resources.backup_import_title
import com.leclaude.tableurplus.resources.backup_import_unreadable
import com.leclaude.tableurplus.resources.backup_imported
import com.leclaude.tableurplus.resources.backup_merge
import com.leclaude.tableurplus.resources.backup_replace
import com.leclaude.tableurplus.resources.backup_save_failed
import com.leclaude.tableurplus.resources.backup_saved
import com.leclaude.tableurplus.resources.backup_skipped
import com.leclaude.tableurplus.ui.components.DestructiveTextButton
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Fichier valable et données déjà présentes : fusionner ou remplacer. */
@Composable
fun ImportDialog(file: BackupFile, onConfirm: (ImportMode) -> Unit, onDismiss: () -> Unit) {
    val games = file.papayoo.size + file.skyjo.size
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(pluralStringResource(Res.plurals.backup_import_title, games, games)) },
        text = { Text(stringResource(Res.string.backup_import_choice)) },
        confirmButton = {
            FlowRow {
                DestructiveTextButton(stringResource(Res.string.backup_replace), { onConfirm(ImportMode.REPLACE) })
                TextButton(onClick = { onConfirm(ImportMode.MERGE) }) { Text(stringResource(Res.string.backup_merge)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
internal fun backupMessageText(message: BackupMessage): String = when (message) {
    BackupMessage.Saved -> stringResource(Res.string.backup_saved)

    BackupMessage.SaveFailed -> stringResource(Res.string.backup_save_failed)

    is BackupMessage.Imported -> importedText(message.result)

    is BackupMessage.ImportFailed -> stringResource(
        when (message.error) {
            null -> Res.string.backup_import_unreadable
            BackupError.NOT_A_BACKUP -> Res.string.backup_import_not_backup
            BackupError.NEWER_VERSION -> Res.string.backup_import_newer
            BackupError.INVALID_CONTENT -> Res.string.backup_import_invalid
        },
    )
}

/** « 3 parties importées · 2 déjà présentes ». */
@Composable
private fun importedText(result: ImportResult): String {
    val added = pluralStringResource(Res.plurals.backup_imported, result.gamesAdded, result.gamesAdded)
    if (result.gamesSkipped == 0) return added
    return added + " · " + pluralStringResource(Res.plurals.backup_skipped, result.gamesSkipped, result.gamesSkipped)
}
