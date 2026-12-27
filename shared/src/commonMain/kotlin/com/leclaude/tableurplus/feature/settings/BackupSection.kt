package com.leclaude.tableurplus.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.feature.backup.AutoBackupUi
import com.leclaude.tableurplus.feature.backup.BackupActions
import com.leclaude.tableurplus.feature.backup.BackupUiState
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.backup_auto
import com.leclaude.tableurplus.resources.backup_auto_last
import com.leclaude.tableurplus.resources.backup_auto_not_yet
import com.leclaude.tableurplus.resources.backup_auto_when
import com.leclaude.tableurplus.resources.backup_choose_file
import com.leclaude.tableurplus.resources.backup_choose_other
import com.leclaude.tableurplus.resources.backup_download_detail
import com.leclaude.tableurplus.resources.backup_export
import com.leclaude.tableurplus.resources.backup_export_detail
import com.leclaude.tableurplus.resources.backup_file
import com.leclaude.tableurplus.resources.backup_file_unknown
import com.leclaude.tableurplus.resources.backup_import
import com.leclaude.tableurplus.resources.backup_import_detail
import com.leclaude.tableurplus.resources.backup_manual
import com.leclaude.tableurplus.resources.backup_manual_save
import com.leclaude.tableurplus.resources.backup_manual_text
import com.leclaude.tableurplus.resources.backup_none
import com.leclaude.tableurplus.resources.backup_none_text
import com.leclaude.tableurplus.resources.backup_share
import com.leclaude.tableurplus.resources.backup_share_detail
import com.leclaude.tableurplus.resources.ic_check
import com.leclaude.tableurplus.resources.ic_folder
import com.leclaude.tableurplus.resources.ic_import
import com.leclaude.tableurplus.resources.ic_info
import com.leclaude.tableurplus.resources.ic_save
import com.leclaude.tableurplus.resources.ic_share
import com.leclaude.tableurplus.resources.settings_backup
import com.leclaude.tableurplus.resources.settings_backup_text
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.PenButton
import com.leclaude.tableurplus.ui.format.relativeDateInSentence
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Long

/** Sauvegarde automatique, puis export, partage et import. */
@Composable
internal fun BackupSection(backup: BackupUiState, actions: BackupActions) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            SettingsHeading(stringResource(Res.string.settings_backup))
            Detail(stringResource(Res.string.settings_backup_text))
        }
        Card(shape = CardShape, modifier = Modifier.fillMaxWidth()) {
            val auto = backup.autoBackup
            when {
                !backup.canAutoSave -> ManualBackup(backup, actions.onExport)
                auto == null -> NoFile(actions.onChooseAutoFile)
                else -> AutoBackup(auto, backup.now, actions.onChooseAutoFile)
            }
        }
        Row(
            modifier = Modifier.height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val tile = Modifier
                .weight(1f)
                .fillMaxHeight()
            val enabled = !backup.busy
            Tile(
                Res.drawable.ic_save,
                stringResource(Res.string.backup_export),
                stringResource(
                    if (backup.canAutoSave) Res.string.backup_export_detail else Res.string.backup_download_detail,
                ),
                enabled,
                actions.onExport,
                tile,
            )
            Tile(
                Res.drawable.ic_share,
                stringResource(Res.string.backup_share),
                stringResource(Res.string.backup_share_detail),
                enabled,
                actions.onShare,
                tile,
            )
            Tile(
                Res.drawable.ic_import,
                stringResource(Res.string.backup_import),
                stringResource(Res.string.backup_import_detail),
                enabled,
                actions.onImport,
                tile,
            )
        }
    }
}

@Composable
private fun AutoBackup(auto: AutoBackupUi, now: Long, onChooseFile: () -> Unit) {
    val last = auto.savedAt?.let { stringResource(Res.string.backup_auto_last, relativeDateInSentence(it, now)) }
        ?: stringResource(Res.string.backup_auto_not_yet)
    Line(
        icon = Res.drawable.ic_check,
        title = stringResource(Res.string.backup_auto),
        detail = stringResource(Res.string.backup_auto_when) + " " + last,
    )
    HorizontalDivider()
    Line(
        icon = Res.drawable.ic_folder,
        title = stringResource(Res.string.backup_file),
        detail = auto.name ?: stringResource(Res.string.backup_file_unknown),
    ) { PenButton(stringResource(Res.string.backup_choose_other), onClick = onChooseFile) }
}

@Composable
private fun NoFile(onChooseFile: () -> Unit) = ToDo(
    title = stringResource(Res.string.backup_none),
    detail = stringResource(Res.string.backup_none_text),
    action = stringResource(Res.string.backup_choose_file),
    onClick = onChooseFile,
)

/** Safari et Firefox : pas de fichier réécrit tout seul, une sauvegarde à la demande. */
@Composable
private fun ManualBackup(backup: BackupUiState, onExport: () -> Unit) {
    val last = backup.lastBackupAt
        ?.let { stringResource(Res.string.backup_auto_last, relativeDateInSentence(it, backup.now)) }
        ?: stringResource(Res.string.backup_auto_not_yet)
    ToDo(
        title = stringResource(Res.string.backup_manual),
        detail = stringResource(Res.string.backup_manual_text) + " " + last,
        action = stringResource(Res.string.backup_manual_save),
        onClick = { if (!backup.busy) onExport() },
    )
}

@Composable
private fun ToDo(title: String, detail: String, action: String, onClick: () -> Unit) {
    Line(Res.drawable.ic_info, title, detail, tint = MaterialTheme.colorScheme.secondary)
    ActionButton(
        label = action,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
    )
}

@Composable
private fun Line(
    icon: DrawableResource,
    title: String,
    detail: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    action: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint)
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Detail(detail)
        }
        action()
    }
}

@Composable
private fun Tile(
    icon: DrawableResource,
    title: String,
    detail: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Card(onClick = onClick, enabled = enabled, shape = CardShape, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleSmall)
            Detail(detail, TextAlign.Center)
        }
    }
}

@Composable
private fun Detail(text: String, align: TextAlign = TextAlign.Start) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align,
    )
}

private val CardShape = RoundedCornerShape(16.dp)
