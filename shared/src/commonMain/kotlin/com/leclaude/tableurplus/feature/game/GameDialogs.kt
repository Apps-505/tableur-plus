package com.leclaude.tableurplus.feature.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.action_delete
import com.leclaude.tableurplus.resources.action_finish
import com.leclaude.tableurplus.resources.entry_delete_round
import com.leclaude.tableurplus.resources.game_delete
import com.leclaude.tableurplus.resources.game_delete_confirm_text
import com.leclaude.tableurplus.resources.game_delete_confirm_title
import com.leclaude.tableurplus.resources.game_finish_confirm_text
import com.leclaude.tableurplus.resources.game_finish_confirm_title
import com.leclaude.tableurplus.resources.game_undo
import com.leclaude.tableurplus.resources.game_undo_confirm_text
import com.leclaude.tableurplus.ui.components.DestructiveTextButton
import org.jetbrains.compose.resources.stringResource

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

/** « Supprimer la manche [round] », sur la page qui la corrige ; [onDelete] n'est appelé qu'après confirmation. */
@Composable
internal fun DeleteRoundButton(round: Int, onDelete: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        DestructiveTextButton(stringResource(Res.string.entry_delete_round, round), onClick = { confirm = true })
    }
    if (confirm) {
        ConfirmDialog(
            title = stringResource(Res.string.game_undo),
            text = stringResource(Res.string.game_undo_confirm_text, round),
            onDismiss = { confirm = false },
        ) {
            DestructiveTextButton(
                label = stringResource(Res.string.action_delete),
                onClick = {
                    confirm = false
                    onDelete()
                },
            )
        }
    }
}

/** « Supprimer la partie », en bas de son écran ; [onDelete] n'est appelé qu'après confirmation. */
@Composable
fun DeleteGameButton(onDelete: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        DestructiveTextButton(stringResource(Res.string.game_delete), onClick = { confirm = true })
    }
    if (confirm) {
        ConfirmDialog(
            title = stringResource(Res.string.game_delete_confirm_title),
            text = stringResource(Res.string.game_delete_confirm_text),
            onDismiss = { confirm = false },
        ) {
            DestructiveTextButton(
                label = stringResource(Res.string.action_delete),
                onClick = {
                    confirm = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
internal fun ConfirmDialog(title: String, text: String, onDismiss: () -> Unit, confirmButton: @Composable () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = confirmButton,
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
