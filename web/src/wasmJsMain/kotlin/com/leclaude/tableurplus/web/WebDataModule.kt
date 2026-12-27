package com.leclaude.tableurplus.web

import androidx.room3.Room
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import com.leclaude.tableurplus.core.AppInfo
import com.leclaude.tableurplus.core.PlatformFeatures
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.domain.backup.BackupFileStore
import kotlinx.browser.window
import org.koin.dsl.module
import org.w3c.dom.Worker

/**
 * Données propres au navigateur : base Room servie par un Web Worker SQLite (WASM), enregistrée dans
 * l'espace de fichiers privé du site (OPFS), fichiers de sauvegarde, installation et mise à jour, version de l'appli.
 */
val webDataModule = module {
    single {
        Room.databaseBuilder<TableurPlusDatabase>(name = TableurPlusDatabase.NAME)
            .setDriver(WebWorkerSQLiteDriver(sqliteWorker()))
            .build()
    }
    single<BackupFileStore> { WebBackupFiles() }
    single<PlatformFeatures> { WebPlatformFeatures() }
    single { AppInfo(version = WEB_VERSION, device = window.navigator.userAgent) }
}

/** Worker du module npm local web/worker ; webpack le reconnaît et l'empaquette à part. */
@OptIn(ExperimentalWasmJsInterop::class)
private fun sqliteWorker(): Worker = js("""new Worker(new URL("sqlite-wasm-worker/worker.js", import.meta.url))""")
