package com.leclaude.tableurplus.data.di

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Propre à Android : base Room (pilote SQLite d'Android). */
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
}
