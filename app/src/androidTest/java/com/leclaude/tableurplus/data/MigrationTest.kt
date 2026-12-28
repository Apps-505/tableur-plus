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
import com.leclaude.tableurplus.data.repository.DefaultSeriesRepository
import com.leclaude.tableurplus.data.repository.DefaultSkyjoRepository
import com.leclaude.tableurplus.data.settings.DefaultSettingsRepository
import com.leclaude.tableurplus.domain.backup.BackupSettings
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.series.SeriesChoice
import com.leclaude.tableurplus.domain.settings.ThemeMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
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

        val database = openDatabase()
        val players = DefaultPlayerRepository(database.playerDao(), FakeTimeSource()).observePlayers().first()
        assertEquals(listOf("Élodie", "Paul", "Sam"), players.map { it.name })
        assertEquals(listOf("fox", "cat", "dog"), players.map { it.icon })

        val games = DefaultPapayooRepository(database, FakeTimeSource())
        games.createGame(PapayooGameSetup(players.map { it.id }, PapayooVariants.NONE), target = 350)
        assertEquals(players.map { it.id }, games.observeGames().first().single().setup.players)
        database.close()
    }

    @Test
    fun migrate2To3KeepsThePapayooGamesAndAcceptsSkyjoGames() = runTest {
        helper.createDatabase(2).apply {
            execSQL(
                "INSERT INTO players (id, name, name_key, created_at, icon) VALUES " +
                    "(1, 'Élodie', 'élodie', 5, 'fox'), (2, 'Paul', 'paul', 6, 'cat'), (3, 'Sam', 'sam', 7, 'dog')",
            )
            execSQL(
                "INSERT INTO games (id, type, created_at, last_activity_at, finished_manually) " +
                    "VALUES (4, 'papayoo', 8, 9, 0)",
            )
            execSQL("INSERT INTO game_players (game_id, seat, player_id) VALUES (4, 0, 1), (4, 1, 2), (4, 2, 3)")
            execSQL(
                "INSERT INTO papayoo_games (game_id, target, variant_grand_slam, variant_payoo_one_bonus, " +
                    "variant_pass_no_pass_round, variant_exact_score, first_dealer_id, dealer_rotation, " +
                    "draft_detailed) VALUES (4, 350, 1, 0, 0, 0, 2, 'CLOCKWISE', 0)",
            )
            execSQL("INSERT INTO rounds (id, game_id, number, inherited) VALUES (6, 4, 1, 0)")
            execSQL("INSERT INTO papayoo_rounds (round_id, target) VALUES (6, 350)")
            execSQL(
                "INSERT INTO papayoo_scores (round_id, player_id, trick_points) " +
                    "VALUES (6, 1, 100), (6, 2, 150), (6, 3, 0)",
            )
            close()
        }

        helper.runMigrationsAndValidate(3).close()

        val database = openDatabase()
        val papayoo = DefaultPapayooRepository(database, FakeTimeSource()).observeGames().first().single()
        assertEquals(
            PapayooGameSetup(papayoo.setup.players, PapayooVariants(grandSlam = true), PlayerId(2)),
            papayoo.setup,
        )
        assertEquals(listOf(100, 150, 0), papayoo.setup.players.map { papayoo.progress.totals[it] })

        val skyjo = DefaultSkyjoRepository(database, FakeTimeSource())
        val setup = SkyjoGameSetup(papayoo.setup.players, SkyjoGameMode.SURVIVAL.settings)
        skyjo.createGame(setup)
        assertEquals(setup, skyjo.observeGames().first().single().setup)
        database.close()
    }

    @Test
    fun migrate3To4KeepsTheThemeAndTheGames() = runTest {
        helper.createDatabase(3).apply {
            execSQL(
                "INSERT INTO players (id, name, name_key, created_at, icon) VALUES (1, 'Élodie', 'élodie', 5, 'fox')",
            )
            execSQL("INSERT INTO app_settings (id, theme_mode) VALUES (0, 'DARK')")
            close()
        }

        helper.runMigrationsAndValidate(4).close()

        val database = openDatabase()
        assertEquals("Élodie", database.playerDao().getAll().single().name)
        val settings = DefaultSettingsRepository(database.settingsDao())
        assertEquals(ThemeMode.DARK, settings.observeThemeMode().first())
        // Aucune sauvegarde n'existait : aucun fichier choisi, aucune date, proposition de restauration sans réponse.
        assertEquals(BackupSettings(), settings.observeBackup().first())
        database.close()
    }

    @Test
    fun migrate4To5KeepsTheSkyjoGamesWithoutMeFirst() = runTest {
        helper.createDatabase(4).apply {
            execSQL(
                "INSERT INTO players (id, name, name_key, created_at, icon) VALUES " +
                    "(1, 'Élodie', 'élodie', 5, 'fox'), (2, 'Paul', 'paul', 6, 'cat')",
            )
            execSQL(
                "INSERT INTO games (id, type, created_at, last_activity_at, finished_manually) " +
                    "VALUES (4, 'skyjo', 8, 9, 0)",
            )
            execSQL("INSERT INTO game_players (game_id, seat, player_id) VALUES (4, 0, 1), (4, 1, 2)")
            execSQL(
                "INSERT INTO skyjo_games (game_id, setting_point_limit, setting_closing_bonus, setting_rescue, " +
                    "setting_survival, setting_rescue_kit, setting_identical_row, setting_straight, " +
                    "setting_gambler, setting_gambler_on_last_turn, setting_double_discard) " +
                    "VALUES (4, 150, 1, 0, 0, 0, 0, 0, 0, 0, 1)",
            )
            execSQL("INSERT INTO rounds (id, game_id, number, inherited) VALUES (6, 4, 1, 0)")
            execSQL("INSERT INTO skyjo_rounds (round_id, closer_id) VALUES (6, 1)")
            execSQL("INSERT INTO skyjo_scores (round_id, player_id, cards) VALUES (6, 1, 5), (6, 2, 12)")
            close()
        }

        helper.runMigrationsAndValidate(5).close()

        val database = openDatabase()
        val repository = DefaultSkyjoRepository(database, FakeTimeSource())
        val game = repository.observeGames().first().single()
        val variants = SkyjoVariants(closingBonus = true, doubleDiscard = true)
        assertEquals(SkyjoGameSettings(SkyjoGameEnd.PointLimit(150), variants), game.setup.settings)
        // Coup double : 5 − 5.
        assertEquals(listOf(0, 12), game.setup.players.map { game.progress.totals[it] })

        val setup = game.setup.copy(settings = SkyjoGameSettings(variants = SkyjoVariants(meFirst = true)))
        repository.createGame(setup)
        assertEquals(setup, repository.observeGames().first().single { it.id != 4L }.setup)
        database.close()
    }

    @Test
    fun migrate5To6KeepsTheGamesAndAcceptsSeries() = runTest {
        helper.createDatabase(5).apply {
            execSQL(
                "INSERT INTO players (id, name, name_key, created_at, icon) VALUES " +
                    "(1, 'Élodie', 'élodie', 5, 'fox'), (2, 'Paul', 'paul', 6, 'cat')",
            )
            execSQL(
                "INSERT INTO games (id, type, created_at, last_activity_at, finished_manually) " +
                    "VALUES (4, 'skyjo', 8, 9, 0)",
            )
            execSQL("INSERT INTO game_players (game_id, seat, player_id) VALUES (4, 0, 1), (4, 1, 2)")
            execSQL(
                "INSERT INTO skyjo_games (game_id, setting_point_limit, setting_closing_bonus, setting_rescue, " +
                    "setting_survival, setting_rescue_kit, setting_identical_row, setting_straight, " +
                    "setting_gambler, setting_gambler_on_last_turn, setting_double_discard, setting_me_first) " +
                    "VALUES (4, 100, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1)",
            )
            close()
        }

        helper.runMigrationsAndValidate(6).close()

        val database = openDatabase()
        val game = DefaultSkyjoRepository(database, FakeTimeSource()).observeGames().first().single()
        assertEquals(SkyjoGameSettings(variants = SkyjoVariants(meFirst = true)), game.setup.settings)
        val series = DefaultSeriesRepository(database)
        assertEquals(emptyList(), series.observeSeries().first())
        series.setSeries(game.id, SeriesChoice(created = listOf("Réveillon")))
        assertEquals(setOf(4L), series.observeSeries().first().single().gameIds)
        database.close()
    }

    @Test
    fun migrate6To7KeepsThePapayooGamesAndAcceptsRevenges() = runTest {
        helper.createDatabase(6).apply {
            execSQL(
                "INSERT INTO players (id, name, name_key, created_at, icon) VALUES " +
                    "(1, 'Élodie', 'élodie', 5, 'fox'), (2, 'Paul', 'paul', 6, 'cat'), (3, 'Sam', 'sam', 7, 'dog')",
            )
            execSQL(
                "INSERT INTO games (id, type, created_at, last_activity_at, finished_manually) " +
                    "VALUES (4, 'papayoo', 8, 9, 0)",
            )
            execSQL("INSERT INTO game_players (game_id, seat, player_id) VALUES (4, 0, 1), (4, 1, 2), (4, 2, 3)")
            execSQL(
                "INSERT INTO papayoo_games (game_id, target, variant_grand_slam, variant_payoo_one_bonus, " +
                    "variant_pass_no_pass_round, variant_exact_score, first_dealer_id, dealer_rotation, " +
                    "draft_detailed) VALUES (4, 350, 1, 0, 0, 0, 2, 'CLOCKWISE', 0)",
            )
            execSQL("INSERT INTO rounds (id, game_id, number, inherited) VALUES (6, 4, 1, 0)")
            execSQL("INSERT INTO papayoo_rounds (round_id, target, papayoo_holder_id) VALUES (6, 350, 2)")
            execSQL(
                "INSERT INTO papayoo_scores (round_id, player_id, trick_points) " +
                    "VALUES (6, 1, 100), (6, 2, 150), (6, 3, 0)",
            )
            // Manche en cours de saisie.
            execSQL(
                "INSERT INTO papayoo_draft_scores (game_id, player_id, trick_points, has_papayoo, " +
                    "has_payoo_one, payoos, has_detail_papayoo, is_detail_player) VALUES (4, 1, 30, 1, 0, 0, 0, 0)",
            )
            close()
        }

        helper.runMigrationsAndValidate(7).close()

        val database = openDatabase()
        val repository = DefaultPapayooRepository(database, FakeTimeSource())
        val game = repository.observeGames().first().single()
        val players = game.setup.players
        assertEquals(PapayooVariants(grandSlam = true), game.setup.variants)
        assertEquals(listOf(100, 150, 0), players.map { game.progress.totals[it] })
        assertEquals(PlayerId(2) to null, game.records.single().input.let { it.papayooHolder to it.papayooGiver })
        assertEquals(PapayooEntryDraft(trickPoints = mapOf(PlayerId(1) to 30), papayooHolder = PlayerId(1)), game.entry)

        val setup = PapayooGameSetup(players, PapayooVariants(revenge = PapayooRevengeVariant(35)))
        val id = repository.createGame(setup, target = 350)
        val input = PapayooRoundInput(
            trickPoints = players.zip(listOf(100, 100, 50)).toMap(),
            papayooHolder = PlayerId(1),
            papayooGiver = PlayerId(3),
        )
        repository.addRound(id, input)
        val saved = repository.observeGames().first().single { it.id == id }
        assertEquals(setup, saved.setup)
        assertEquals(input, saved.records.single().input)
        database.close()
    }

    private fun openDatabase() =
        Room.databaseBuilder<TableurPlusDatabase>(instrumentation.targetContext, file.absolutePath)
            .setDriver(AndroidSQLiteDriver())
            .build()

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
