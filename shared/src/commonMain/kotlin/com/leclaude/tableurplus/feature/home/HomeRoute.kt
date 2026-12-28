package com.leclaude.tableurplus.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.core.InstallOption
import com.leclaude.tableurplus.core.PlatformNotice
import com.leclaude.tableurplus.domain.backup.AUTO_BACKUP_FILE_NAME
import com.leclaude.tableurplus.feature.backup.BackupActions
import com.leclaude.tableurplus.feature.backup.BackupLaunchers
import com.leclaude.tableurplus.feature.backup.BackupUiState
import com.leclaude.tableurplus.feature.backup.BackupViewModel
import com.leclaude.tableurplus.feature.backup.ImportDialog
import com.leclaude.tableurplus.feature.backup.backupMessageText
import com.leclaude.tableurplus.feature.backup.rememberBackupLaunchers
import com.leclaude.tableurplus.feature.platform.IosInstallDialog
import com.leclaude.tableurplus.feature.platform.PlatformActions
import com.leclaude.tableurplus.feature.platform.PlatformViewModel
import com.leclaude.tableurplus.feature.settings.SettingsSheet
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.backup_share_title
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Long

@Composable
fun HomeRoute(
    onNewGame: () -> Unit,
    onOpenGame: (PlayableGame, Long) -> Unit,
    onReplay: (PlayableGame, Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
    backupViewModel: BackupViewModel = koinViewModel(),
    platformViewModel: PlatformViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val backup by backupViewModel.uiState.collectAsStateWithLifecycle()
    val platform by platformViewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var settings by rememberSaveable { mutableStateOf(false) }
    var iosHelp by rememberSaveable { mutableStateOf(false) }
    val install = {
        if (platform.install == InstallOption.IOS_INSTRUCTIONS) iosHelp = true else platformViewModel.install()
        platformViewModel.answer(PlatformNotice.INSTALL)
    }
    val launchers = rememberBackupLaunchers(
        onExportFile = backupViewModel::exportTo,
        onImportFile = backupViewModel::importFrom,
        onAutoFile = backupViewModel::setAutoFile,
    )
    val actions = backupActions(backupViewModel, launchers)
    BackupResults(backup, backupViewModel, launchers, snackbar)
    Box(modifier = modifier.fillMaxSize()) {
        HomeScreen(
            state,
            HomeActions(onNewGame, onOpenGame, onReplay, onSettings = { settings = true }),
            Modifier,
            backup,
            actions,
            platform.notices,
            PlatformActions(install, platformViewModel::answer),
        )
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
    if (settings) {
        SettingsSheet(
            backup = backup,
            actions = actions,
            onDismiss = { settings = false },
            onInstall = install.takeIf { platform.install != InstallOption.NONE },
        )
    }
    if (iosHelp) IosInstallDialog(onDismiss = { iosHelp = false })
    backup.importRequest?.let { ImportDialog(it, actions.onAnswerImport, onDismiss = { actions.onAnswerImport(null) }) }
}

private fun backupActions(viewModel: BackupViewModel, launchers: BackupLaunchers) = BackupActions(
    onExport = { launchers.export(viewModel.suggestedFileName()) },
    onShare = viewModel::share,
    onImport = launchers.import,
    onChooseAutoFile = { launchers.chooseAutoFile(AUTO_BACKUP_FILE_NAME) },
    onSnooze = viewModel::snoozeReminder,
    onStartWithout = viewModel::startWithoutRestore,
    onAnswerImport = viewModel::answerImport,
)

/** Ouvre la feuille de partage quand la copie est prête, et affiche le résultat d'une sauvegarde ou d'un import. */
@Composable
private fun BackupResults(
    backup: BackupUiState,
    viewModel: BackupViewModel,
    launchers: BackupLaunchers,
    snackbar: SnackbarHostState,
) {
    val shareTitle = stringResource(Res.string.backup_share_title)
    LaunchedEffect(backup.shareUri) {
        backup.shareUri?.let {
            launchers.share(it, shareTitle)
            viewModel.onShared()
        }
    }
    val text = backup.message?.let { backupMessageText(it) }
    LaunchedEffect(backup.message) {
        text?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }
}
