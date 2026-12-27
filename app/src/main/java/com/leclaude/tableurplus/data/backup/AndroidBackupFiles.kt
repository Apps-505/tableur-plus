package com.leclaude.tableurplus.data.backup

import android.content.Context
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.leclaude.tableurplus.domain.backup.BackupFileException
import com.leclaude.tableurplus.domain.backup.BackupFileStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Fichiers de sauvegarde sur Android : documents choisis par l'utilisateur, copie partagée par le FileProvider. */
class AndroidBackupFiles(private val context: Context, private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO) :
    BackupFileStore {

    override suspend fun write(uri: String, text: String) = io {
        // « t » vide d'abord le fichier : une sauvegarde plus courte ne laisse rien de l'ancienne.
        val stream = context.contentResolver.openOutputStream(uri.toUri(), "wt") ?: throw IOException(INACCESSIBLE)
        stream.bufferedWriter().use { it.write(text) }
    }

    override suspend fun read(uri: String): String = io {
        val stream = context.contentResolver.openInputStream(uri.toUri()) ?: throw IOException(INACCESSIBLE)
        stream.bufferedReader().use { it.readText() }
    }

    /** Copie dans le cache de l'application, à la place de la précédente. */
    override suspend fun shareable(text: String, name: String): String = io {
        val folder = File(context.cacheDir, SHARE_FOLDER).apply { mkdirs() }
        folder.listFiles()?.forEach { it.delete() }
        val file = File(folder, name).apply { writeText(text) }
        FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, file).toString()
    }

    @Suppress("SwallowedException") // Sans nom, l'écran dit seulement qu'un fichier est choisi.
    override suspend fun displayName(uri: String): String? = try {
        io {
            context.contentResolver
                .query(uri.toUri(), arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }
    } catch (e: BackupFileException) {
        null
    }

    /** Exécute un accès hors du fil principal ; ses erreurs deviennent des [BackupFileException]. */
    private suspend fun <T> io(block: () -> T): T = withContext(ioDispatcher) {
        try {
            block()
        } catch (e: IOException) {
            throw BackupFileException(e.message.orEmpty(), e)
        } catch (e: SecurityException) {
            throw BackupFileException(e.message.orEmpty(), e)
        } catch (e: IllegalArgumentException) {
            // Fichier disparu ou appli qui le fournissait désinstallée.
            throw BackupFileException(e.message.orEmpty(), e)
        }
    }

    private companion object {
        const val SHARE_FOLDER = "backups"
        const val AUTHORITY_SUFFIX = ".files"
        const val INACCESSIBLE = "Fichier inaccessible"
    }
}
