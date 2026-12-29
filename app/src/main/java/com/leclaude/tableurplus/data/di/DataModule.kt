package com.leclaude.tableurplus.data.di

import android.os.Build
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.leclaude.tableurplus.core.AppInfo
import com.leclaude.tableurplus.core.NoPlatformFeatures
import com.leclaude.tableurplus.core.PlatformFeatures
import com.leclaude.tableurplus.data.backup.AndroidBackupFiles
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.domain.backup.BackupFileStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.bind
import org.koin.dsl.module

/** Propre à Android : base Room (pilote SQLite d'Android), fichiers de sauvegarde, version. */
val dataModule = module {
    single {
        val context = androidContext()
        Room.databaseBuilder<TableurPlusDatabase>(
            context,
            context.getDatabasePath(TableurPlusDatabase.NAME).absolutePath,
        )
            .setDriver(AndroidSQLiteDriver())
            .build()
    }
    single<PlatformFeatures> { NoPlatformFeatures }
    single { AndroidBackupFiles(androidContext()) } bind BackupFileStore::class
    single {
        val context = androidContext()
        AppInfo(
            version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
            device = "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}",
        )
    }
}
