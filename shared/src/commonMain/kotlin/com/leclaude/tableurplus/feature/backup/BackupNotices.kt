package com.leclaude.tableurplus.feature.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.backup.BackupReminder
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.backup_export
import com.leclaude.tableurplus.resources.backup_later
import com.leclaude.tableurplus.resources.backup_reminder_days
import com.leclaude.tableurplus.resources.backup_reminder_never
import com.leclaude.tableurplus.resources.backup_reminder_text
import com.leclaude.tableurplus.resources.restore_action
import com.leclaude.tableurplus.resources.restore_skip
import com.leclaude.tableurplus.resources.restore_text
import com.leclaude.tableurplus.resources.restore_title
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.SecondaryButton
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Premier lancement : restaurer une sauvegarde, ou commencer sans. */
@Composable
internal fun RestoreCard(busy: Boolean, actions: BackupActions) = Notice(
    title = stringResource(Res.string.restore_title),
    text = stringResource(Res.string.restore_text),
    action = stringResource(Res.string.restore_action) to { if (!busy) actions.onImport() },
    dismiss = stringResource(Res.string.restore_skip) to actions.onStartWithout,
)

/** Rappel de sauvegarde : exporter maintenant, ou plus tard. */
@Composable
internal fun ReminderCard(reminder: BackupReminder.Reminder, busy: Boolean, actions: BackupActions) = Notice(
    title = reminder.daysSinceBackup?.let { pluralStringResource(Res.plurals.backup_reminder_days, it, it) }
        ?: stringResource(Res.string.backup_reminder_never),
    text = stringResource(Res.string.backup_reminder_text),
    action = stringResource(Res.string.backup_export) to { if (!busy) actions.onExport() },
    dismiss = stringResource(Res.string.backup_later) to actions.onSnooze,
)

/** Message de l'accueil, avec une action et une autre pour le fermer. */
@Composable
internal fun Notice(title: String, text: String, action: Pair<String, () -> Unit>, dismiss: Pair<String, () -> Unit>) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionButton(action.first, action.second)
                SecondaryButton(dismiss.first, dismiss.second)
            }
        }
    }
}
