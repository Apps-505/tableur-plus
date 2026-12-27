package com.leclaude.tableurplus.feature.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.leclaude.tableurplus.domain.backup.BACKUP_MIME_TYPE

/**
 * Sélecteurs de documents Android, sans aucune permission, et feuille de partage. Le fichier de la sauvegarde
 * automatique garde son autorisation d'écriture après un redémarrage.
 */
@Composable
actual fun rememberBackupLaunchers(
    onExportFile: (String) -> Unit,
    onImportFile: (String) -> Unit,
    onAutoFile: (String) -> Unit,
): BackupLaunchers {
    val context = LocalContext.current
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) {
        it?.let { uri -> onExportFile(uri.toString()) }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let { uri -> onImportFile(uri.toString()) }
    }
    val autoFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) {
        it?.let { uri ->
            keepAccess(context, uri)
            onAutoFile(uri.toString())
        }
    }
    return remember(export, import, autoFile, context) {
        BackupLaunchers(
            export = export::launch,
            // Certains gestionnaires de fichiers ne reconnaissent pas le type JSON : tous les fichiers sont proposés.
            import = { import.launch(arrayOf(BACKUP_MIME_TYPE, "*/*")) },
            chooseAutoFile = autoFile::launch,
            share = { uri, title ->
                val send = Intent(Intent.ACTION_SEND)
                    .setType(BACKUP_MIME_TYPE)
                    .putExtra(Intent.EXTRA_STREAM, uri.toUri())
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, title))
            },
        )
    }
}

private fun keepAccess(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
    } catch (ignored: SecurityException) {
        // Autorisation refusée par le fournisseur du fichier : il reste utilisable jusqu'au redémarrage.
    }
}
