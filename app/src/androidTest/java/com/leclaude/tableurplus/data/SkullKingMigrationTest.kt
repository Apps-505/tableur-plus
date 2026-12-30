package com.leclaude.tableurplus.data

import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultCounterRepository
import com.leclaude.tableurplus.data.repository.DefaultSkullKingRepository
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

/** Migration vers les tables du Skull King, vérifiée comme les autres (`MigrationTest`). */
@RunWith(AndroidJUnit4::class)
class SkullKingMigrationTest {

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

    /** Un compteur déjà nommé « Skull King » garde son nom et sa partie. */
    @Test
    fun migrate8To9KeepsTheCountersAndAcceptsSkullKing() = runTest {
        helper.createDatabase(8).apply {
            execSQL(
                "INSERT INTO players (id, name, name_key, created_at, icon) VALUES " +
                    "(1, 'Élodie', 'élodie', 5, 'fox'), (2, 'Paul', 'paul', 6, 'cat')",
            )
            execSQL(
                "INSERT INTO counters (id, name, name_key, icon, score_order, end_target, end_rounds, created_at) " +
                    "VALUES (3, 'Skull King', 'skull king', 'fox', 'HIGHEST_WINS', NULL, 10, 7)",
            )
            execSQL(
                "INSERT INTO games (id, type, created_at, last_activity_at, finished_manually) " +
                    "VALUES (4, 'counter', 8, 9, 0)",
            )
            execSQL("INSERT INTO game_players (game_id, seat, player_id) VALUES (4, 0, 2), (4, 1, 1)")
            execSQL("INSERT INTO counter_games (game_id, counter_id, end_target, end_rounds) VALUES (4, 3, NULL, 10)")
            execSQL("INSERT INTO rounds (id, game_id, number, inherited) VALUES (6, 4, 1, 0)")
            execSQL("INSERT INTO counter_scores (round_id, player_id, points) VALUES (6, 1, -10), (6, 2, 20)")
            close()
        }

        helper.runMigrationsAndValidate(9).close()

        val database = openDatabase()
        val counted = DefaultCounterRepository(database, FakeTimeSource()).observeGames().first().single()
        assertEquals("Skull King", counted.counter.name)
        assertEquals(mapOf(PlayerId(2) to 20, PlayerId(1) to -10), counted.progress.totals)

        val games = DefaultSkullKingRepository(database, FakeTimeSource())
        val setup = SkullKingGameSetup(listOf(PlayerId(2), PlayerId(1)), firstDealer = PlayerId(1))
        val id = games.createGame(setup)
        val input = SkullKingRoundInput(
            mapOf(PlayerId(2) to SkullKingPlayerRound(1, 1, bonus = 30), PlayerId(1) to SkullKingPlayerRound(1, 0)),
        )
        games.addRound(id, input)
        val saved = games.observeGames().first().single()
        assertEquals(setup, saved.setup)
        assertEquals(mapOf(PlayerId(2) to 50, PlayerId(1) to -10), saved.progress.totals)
        database.close()
    }

    private fun openDatabase() =
        Room.databaseBuilder<TableurPlusDatabase>(instrumentation.targetContext, file.absolutePath)
            .setDriver(AndroidSQLiteDriver())
            .build()

    private companion object {
        const val TEST_DB = "skull-king-migration-test.db"
    }
}
