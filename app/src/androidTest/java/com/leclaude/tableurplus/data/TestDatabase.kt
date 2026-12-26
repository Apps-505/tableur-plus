package com.leclaude.tableurplus.data

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import java.util.UUID

/** Base temporaire et vide, propre à chaque test (fichier unique dans le cache de l'appli de test). */
fun inMemoryDatabase(): TableurPlusDatabase {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val file = context.cacheDir.resolve("test-${UUID.randomUUID()}.db")
    return Room.databaseBuilder<TableurPlusDatabase>(context, file.absolutePath)
        .setDriver(AndroidSQLiteDriver())
        .build()
}

/** Horloge manuelle : chaque lecture avance d'une milliseconde. */
class FakeTimeSource(private var current: Long = 1_000) : TimeSource {
    override fun now(): Long = current++
}
