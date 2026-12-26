package com.leclaude.tableurplus.feature.backup

import androidx.compose.runtime.Composable

/**
 * Fenêtres de la plateforme pour les fichiers : choisir où écrire une sauvegarde, choisir un fichier à importer,
 * choisir le fichier de la sauvegarde automatique, partager une copie.
 */
class BackupLaunchers(
    val export: (suggestedName: String) -> Unit,
    val import: () -> Unit,
    val chooseAutoFile: (suggestedName: String) -> Unit,
    val share: (uri: String, title: String) -> Unit,
)

/** Chaque fonction reçoit l'adresse du fichier choisi ; rien n'est appelé si le choix est abandonné. */
@Composable
expect fun rememberBackupLaunchers(
    onExportFile: (String) -> Unit = {},
    onImportFile: (String) -> Unit = {},
    onAutoFile: (String) -> Unit = {},
): BackupLaunchers
