@file:OptIn(ExperimentalWasmJsInterop::class)

package com.leclaude.tableurplus.web

import com.leclaude.tableurplus.domain.backup.BackupFileException
import com.leclaude.tableurplus.domain.backup.BackupFileStore
import com.leclaude.tableurplus.platform.tableurPlusWeb
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.await

/**
 * Fichiers de sauvegarde du navigateur (adresses : voir `tableur-plus-web.js`) : fichier choisi puis réécrit si le
 * navigateur le permet (Chrome, Edge), téléchargement ailleurs.
 */
class WebBackupFiles : BackupFileStore {
    override val canAutoSave: Boolean = tableurPlusWeb.canAutoSave()

    override suspend fun write(uri: String, text: String) {
        when (val result = browser { tableurPlusWeb.write(uri, text).await<JsString>().toString() }) {
            "ok" -> Unit
            "permission" -> throw BackupFileException("Autorisation à redemander", permissionNeeded = true)
            else -> throw BackupFileException("Fichier inaccessible : $result")
        }
    }

    override suspend fun read(uri: String): String = browser { tableurPlusWeb.read(uri).await<JsString?>()?.toString() }
        ?: throw BackupFileException("Fichier inconnu")

    override suspend fun shareable(text: String, name: String): String = tableurPlusWeb.shareable(text, name)

    override suspend fun displayName(uri: String): String? =
        browser { tableurPlusWeb.fileName(uri).await<JsString?>()?.toString() }

    /** Une erreur du navigateur (fichier supprimé, disque plein…) devient une [BackupFileException]. */
    @Suppress("TooGenericExceptionCaught") // Le navigateur ne garantit pas le type de l'erreur.
    private suspend fun <T> browser(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        throw BackupFileException(e.message ?: "Erreur du navigateur", e)
    }
}
