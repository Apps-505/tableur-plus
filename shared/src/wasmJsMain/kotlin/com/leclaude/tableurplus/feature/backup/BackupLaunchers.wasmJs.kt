@file:OptIn(ExperimentalWasmJsInterop::class)

package com.leclaude.tableurplus.feature.backup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.leclaude.tableurplus.platform.tableurPlusWeb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.await
import kotlinx.coroutines.launch
import kotlin.js.Promise

/** Fichiers du navigateur (`tableur-plus-web.js`) : choix ou téléchargement, choix d'un fichier, partage. */
@Composable
actual fun rememberBackupLaunchers(
    onExportFile: (String) -> Unit,
    onImportFile: (String) -> Unit,
    onAutoFile: (String) -> Unit,
): BackupLaunchers {
    val scope = rememberCoroutineScope()
    return remember(scope) {
        BackupLaunchers(
            export = { name -> scope.onChosen(tableurPlusWeb.pickExport(name), onExportFile) },
            import = { scope.onChosen(tableurPlusWeb.pickImport(), onImportFile) },
            chooseAutoFile = { name -> scope.onChosen(tableurPlusWeb.pickAuto(name), onAutoFile) },
            share = { uri, title -> scope.launch { tableurPlusWeb.share(uri, title).await<JsAny?>() } },
            authorizeAutoFile = { onResult ->
                val answer = tableurPlusWeb.requestAutoPermission()
                scope.launch { onResult(answer.await<JsBoolean>().toBoolean()) }
            },
        )
    }
}

/** La fenêtre est ouverte dès l'appui, comme l'exige le navigateur ; seule la réponse est attendue. */
private fun CoroutineScope.onChosen(choice: Promise<JsString?>, onFile: (String) -> Unit) {
    launch { choice.await<JsString?>()?.let { onFile(it.toString()) } }
}
