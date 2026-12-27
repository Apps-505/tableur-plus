package com.leclaude.tableurplus.web

import androidx.room3.Room
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import com.leclaude.tableurplus.core.AppInfo
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.domain.backup.BackupFileException
import com.leclaude.tableurplus.domain.backup.BackupFileStore
import org.koin.dsl.module
import org.w3c.dom.Worker

/**
 * Données propres au navigateur : base Room servie par un Web Worker SQLite (WASM), enregistrée dans
 * l'espace de fichiers privé du site (OPFS), et version de l'appli.
 */
val webDataModule = module {
    single {
        Room.databaseBuilder<TableurPlusDatabase>(name = TableurPlusDatabase.NAME)
            .setDriver(WebWorkerSQLiteDriver(sqliteWorker()))
            .build()
    }
    single<BackupFileStore> { NoBackupFiles }
    single { AppInfo(version = WEB_VERSION) }
}

/** Worker du module npm local web/worker ; webpack le reconnaît et l'empaquette à part. */
@OptIn(ExperimentalWasmJsInterop::class)
private fun sqliteWorker(): Worker = js("""new Worker(new URL("sqlite-wasm-worker/worker.js", import.meta.url))""")

/** Fichiers de sauvegarde à venir : leurs boutons sont sans effet (docs/ARCHITECTURE.md, « Version web »). */
private object NoBackupFiles : BackupFileStore {
    override suspend fun write(uri: String, text: String) = unavailable()

    override suspend fun read(uri: String): String = unavailable()

    override suspend fun shareable(text: String, name: String): String = unavailable()

    override suspend fun displayName(uri: String): String? = null

    private fun unavailable(): Nothing = throw BackupFileException("Fichiers indisponibles dans le navigateur")
}
