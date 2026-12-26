package com.leclaude.tableurplus.data

import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultPapayooRepository
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.domain.papayoo.model.Variants
import com.leclaude.tableurplus.domain.papayoo.rules.GameSetup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

/** Migrations du schéma, vérifiées à partir des schémas exportés dans `shared/schemas/`. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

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
    fun migrate1To2KeepsThePlayersAndAcceptsPapayooGames() = runTest {
        helper.createDatabase(1).apply {
            execSQL(
                "INSERT INTO players (id, name, name_key, created_at, icon) VALUES " +
                    "(1, 'Élodie', 'élodie', 5, 'fox'), (2, 'Paul', 'paul', 6, 'cat'), (3, 'Sam', 'sam', 7, 'dog')",
            )
            execSQL("INSERT INTO app_settings (id, theme_mode) VALUES (0, 'DARK')")
            close()
        }

        helper.runMigrationsAndValidate(2).close()

        val database = Room.databaseBuilder<TableurPlusDatabase>(instrumentation.targetContext, file.absolutePath)
            .setDriver(AndroidSQLiteDriver())
            .build()
        val players = DefaultPlayerRepository(database.playerDao(), FakeTimeSource()).observePlayers().first()
        assertEquals(listOf("Élodie", "Paul", "Sam"), players.map { it.name })
        assertEquals(listOf("fox", "cat", "dog"), players.map { it.icon })

        val games = DefaultPapayooRepository(database, FakeTimeSource())
        games.createGame(GameSetup(players.map { it.id }, Variants.NONE), target = 350)
        assertEquals(players.map { it.id }, games.observeGames().first().single().setup.players)
        database.close()
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
