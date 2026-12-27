package com.leclaude.tableurplus.feature.platform

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.core.PlatformNotice
import com.leclaude.tableurplus.feature.backup.Notice
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_ok
import com.leclaude.tableurplus.resources.backup_export
import com.leclaude.tableurplus.resources.backup_later
import com.leclaude.tableurplus.resources.install_action
import com.leclaude.tableurplus.resources.install_ios_data
import com.leclaude.tableurplus.resources.install_ios_text
import com.leclaude.tableurplus.resources.install_ios_title
import com.leclaude.tableurplus.resources.install_text
import com.leclaude.tableurplus.resources.install_title
import com.leclaude.tableurplus.resources.storage_text
import com.leclaude.tableurplus.resources.storage_title
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.CardLine
import org.jetbrains.compose.resources.stringResource

/** Proposition d'installation, montrée une fois ; ensuite, une ligne reste dans les réglages. */
@Composable
internal fun InstallCard(actions: PlatformActions) = Notice(
    title = stringResource(Res.string.install_title),
    text = stringResource(Res.string.install_text),
    action = stringResource(Res.string.install_action) to actions.onInstall,
    dismiss = stringResource(Res.string.backup_later) to { actions.onAnswer(PlatformNotice.INSTALL) },
)

/** Le navigateur ne garantit pas de garder les données : conseil montré une fois. */
@Composable
internal fun StorageCard(actions: PlatformActions, onExport: () -> Unit) = Notice(
    title = stringResource(Res.string.storage_title),
    text = stringResource(Res.string.storage_text),
    action = stringResource(Res.string.backup_export) to {
        actions.onAnswer(PlatformNotice.STORAGE)
        onExport()
    },
    dismiss = stringResource(Res.string.action_ok) to { actions.onAnswer(PlatformNotice.STORAGE) },
)

/** Installation, dans les réglages. */
@Composable
internal fun InstallLine(onInstall: () -> Unit) {
    CardLine(
        title = stringResource(Res.string.install_title),
        detail = stringResource(Res.string.install_text),
    ) { ActionButton(stringResource(Res.string.install_action), onInstall) }
}

/** Safari ne permet pas d'ouvrir l'installation depuis la page : geste à faire soi-même. */
@Composable
fun IosInstallDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.install_ios_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.install_ios_text))
                Text(stringResource(Res.string.install_ios_data))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_ok)) } },
    )
}
