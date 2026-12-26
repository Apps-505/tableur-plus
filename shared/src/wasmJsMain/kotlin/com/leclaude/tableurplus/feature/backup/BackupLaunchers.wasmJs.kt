package com.leclaude.tableurplus.feature.backup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** Sans effet : les fichiers de la version web viendront avec le module `web` (étape 5, docs/ARCHITECTURE.md). */
@Composable
actual fun rememberBackupLaunchers(
    onExportFile: (String) -> Unit,
    onImportFile: (String) -> Unit,
    onAutoFile: (String) -> Unit,
): BackupLaunchers = remember { BackupLaunchers(export = {}, import = {}, chooseAutoFile = {}, share = { _, _ -> }) }
