package com.leclaude.tableurplus.data

import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.leclaude.tableurplus.data.db.NO_COUNTER
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultCounterRepository
import com.leclaude.tableurplus.data.repository.DefaultSeriesRepository
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.series.SeriesChoice
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

/** Migration vers les tables des compteurs, vérifiée comme les autres (`MigrationTest`). */
@RunWith(AndroidJUnit4::class)
class CounterMigrationTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val file = instrumentation.targetContext.getDatabasePath(TEST_DB)

    /** Chaque test part d'un fichier absent : le helper refuse de créer une base qui existe déjà. */
    @Before
    fun deleteDatabase() {
        instrumentation.targetContext.deleteDatabase(TEST_DB)
    }

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = instrumentation,
        file = file,
        driver = AndroidSQLiteDriver(),
        databaseClass = TableurPlusDatabase::class,
    )

    @Test
    fun migrate7To8KeepsTheSeriesAndAcceptsCounters() = runTest {
        helper.createDatabase(7).apply {
            execSQL(
                "INSERT INTO players (id, name, name_key, created_at, icon) VALUES " +
                    "(1, 'Élodie', 'élodie', 5, 'fox'), (2, 'Paul', 'paul', 6, 'cat')",
            )
            execSQL(
                "INSERT INTO games (id, type, created_at, last_activity_at, finished_manually) " +
                    "VALUES (4, 'skyjo', 8, 9, 0), (5, 'skyjo', 10, 11, 0)",
            )
            // Le même nom dans deux jeux, permis depuis le schéma 6.
            execSQL(
                "INSERT INTO series (id, type, name, name_key) VALUES (3, 'skyjo', 'Réveillon', 'réveillon'), " +
                    "(7, 'papayoo', 'Réveillon', 'réveillon')",
            )
            execSQL("INSERT INTO series_games (series_id, game_id) VALUES (3, 4), (3, 5)")
            close()
        }

        helper.runMigrationsAndValidate(8).close()

        val database = openDatabase()
        val series = DefaultSeriesRepository(database)
        assertEquals(
            listOf(3L to setOf(4L, 5L), 7L to emptySet()),
            series.observeSeries().first().map { it.id to it.gameIds },
        )
        assertEquals(listOf(NO_COUNTER, NO_COUNTER), database.seriesDao().getAll().map { it.series.counterId })
        // Une série d'avant garde son nom : il désigne la même.
        series.setSeries(4, SeriesChoice(created = listOf("Réveillon")))
        assertEquals(setOf(4L, 5L), series.observeSeries().first().single().gameIds)

        val counters = DefaultCounterRepository(database, FakeTimeSource())
        val belote = Counter(0, "Belote", "four_leaf_clover", ScoreOrder.HIGHEST_WINS, CounterEnd.Target(1000))
        val players = listOf(PlayerId(2), PlayerId(1))
        val id = counters.createGame(counters.createCounter(belote).getOrThrow(), players, CounterEnd.Manual)
        counters.addRound(id, mapOf(PlayerId(1) to -5, PlayerId(2) to 135))
        val saved = counters.observeGames().first().single()
        assertEquals(players, saved.players)
        assertEquals(mapOf(PlayerId(2) to 135, PlayerId(1) to -5), saved.progress.totals)
        database.close()
    }

    private fun openDatabase() =
        Room.databaseBuilder<TableurPlusDatabase>(instrumentation.targetContext, file.absolutePath)
            .setDriver(AndroidSQLiteDriver())
            .build()

    private companion object {
        const val TEST_DB = "counter-migration-test.db"
    }
}
