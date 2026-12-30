package com.leclaude.tableurplus.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.settings.ThemeMode
import com.leclaude.tableurplus.feature.backup.BackupActions
import com.leclaude.tableurplus.feature.backup.BackupUiState
import com.leclaude.tableurplus.feature.platform.InstallLine
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.about
import com.leclaude.tableurplus.resources.about_independent
import com.leclaude.tableurplus.resources.about_licenses
import com.leclaude.tableurplus.resources.about_licenses_title
import com.leclaude.tableurplus.resources.about_privacy
import com.leclaude.tableurplus.resources.about_summary
import com.leclaude.tableurplus.resources.about_version
import com.leclaude.tableurplus.resources.action_ok
import com.leclaude.tableurplus.resources.app_name
import com.leclaude.tableurplus.resources.ic_expand
import com.leclaude.tableurplus.resources.report_problem
import com.leclaude.tableurplus.resources.report_summary
import com.leclaude.tableurplus.resources.settings_theme
import com.leclaude.tableurplus.resources.settings_title
import com.leclaude.tableurplus.resources.theme_dark
import com.leclaude.tableurplus.resources.theme_light
import com.leclaude.tableurplus.resources.theme_system
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.FormSheet
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Volet « Réglages » de l'accueil. Une action de sauvegarde le referme : son résultat s'affiche sur l'accueil. */
@Composable
internal fun SettingsSheet(
    backup: BackupUiState,
    actions: BackupActions,
    onDismiss: () -> Unit,
    onInstall: (() -> Unit)? = null,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    var about by rememberSaveable { mutableStateOf(false) }
    var reporting by rememberSaveable { mutableStateOf(false) }

    fun closing(action: () -> Unit): () -> Unit = {
        onDismiss()
        action()
    }
    FormSheet(onDismiss = onDismiss) {
        SettingsForm(
            theme = theme,
            onTheme = viewModel::setThemeMode,
            backup = backup,
            actions = actions.copy(
                onExport = closing(actions.onExport),
                onShare = closing(actions.onShare),
                onImport = closing(actions.onImport),
                onChooseAutoFile = closing(actions.onChooseAutoFile),
            ),
            version = viewModel.appInfo.version,
            onReport = { reporting = true },
            onAbout = { about = true },
            onInstall = onInstall?.let(::closing),
        )
    }
    if (about) AboutDialog(viewModel.appInfo.version, onDismiss = { about = false })
    if (reporting) ReportProblemDialog(viewModel.appInfo, onDismiss = { reporting = false })
}

/** Contenu du volet : installation si elle est possible, thème, sauvegarde, signalement, à propos. */
@Composable
fun SettingsForm(
    theme: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    backup: BackupUiState,
    actions: BackupActions,
    version: String,
    onReport: () -> Unit,
    onAbout: () -> Unit,
    onInstall: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        onInstall?.let { InstallLine(it) }
        SettingsHeading(stringResource(Res.string.settings_theme))
        ChoiceRow(
            options = listOf(
                ThemeMode.SYSTEM to stringResource(Res.string.theme_system),
                ThemeMode.LIGHT to stringResource(Res.string.theme_light),
                ThemeMode.DARK to stringResource(Res.string.theme_dark),
            ),
            selected = theme,
            onSelect = onTheme,
        )
        BackupSection(backup, actions)
        Column {
            SettingsLine(stringResource(Res.string.report_problem), stringResource(Res.string.report_summary), onReport)
            SettingsLine(stringResource(Res.string.about), stringResource(Res.string.about_summary, version), onAbout)
        }
    }
}

@Composable
internal fun SettingsHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .padding(top = 4.dp)
            .semantics { heading() },
    )
}

/** Ligne qui ouvre une fenêtre : [title], puis [detail] en petit. */
@Composable
private fun SettingsLine(title: String, detail: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            painter = painterResource(Res.drawable.ic_expand),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.rotate(QUARTER_TURN_LEFT),
        )
    }
}

/** Page publique, exigée par le Play Store : ne pas déplacer `PRIVACY.md` sans changer cette adresse. */
const val PRIVACY_URL = "https://github.com/Apps-505/tableur-plus/blob/main/PRIVACY.md"

/** À propos : version, licences des composants utilisés et politique de confidentialité. */
@Composable
fun AboutDialog(version: String, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.app_name)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(Res.string.about_version, version))
                Text(stringResource(Res.string.about_independent), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(Res.string.about_licenses_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(Res.string.about_licenses), style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_ok)) } },
        dismissButton = {
            TextButton(onClick = { uriHandler.tryOpen(PRIVACY_URL) }) { Text(stringResource(Res.string.about_privacy)) }
        },
    )
}

private const val QUARTER_TURN_LEFT = -90f
