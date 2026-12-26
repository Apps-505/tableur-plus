package com.leclaude.tableurplus.feature.game

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.action_delete
import com.leclaude.tableurplus.resources.action_finish
import com.leclaude.tableurplus.resources.game_finish_confirm_text
import com.leclaude.tableurplus.resources.game_finish_confirm_title
import com.leclaude.tableurplus.resources.game_undo
import com.leclaude.tableurplus.resources.game_undo_confirm_text
import com.leclaude.tableurplus.ui.components.DestructiveTextButton
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.String
import kotlin.Unit

/** Confirmation avant de terminer une partie en cours. */
@Composable
internal fun FinishDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(Res.string.game_finish_confirm_title),
        text = stringResource(Res.string.game_finish_confirm_text),
        onDismiss = onDismiss,
    ) {
        TextButton(
            onClick = {
                onDismiss()
                onConfirm()
            },
        ) { Text(stringResource(Res.string.action_finish)) }
    }
}

/** Confirmation avant de supprimer la dernière manche, la manche [round]. */
@Composable
internal fun UndoDialog(round: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(Res.string.game_undo),
        text = stringResource(Res.string.game_undo_confirm_text, round),
        onDismiss = onDismiss,
    ) {
        DestructiveTextButton(
            label = stringResource(Res.string.action_delete),
            onClick = {
                onDismiss()
                onConfirm()
            },
        )
    }
}

@Composable
private fun ConfirmDialog(title: String, text: String, onDismiss: () -> Unit, confirmButton: @Composable () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = confirmButton,
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
