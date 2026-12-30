package com.leclaude.tableurplus.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.backup.BackupError
import com.leclaude.tableurplus.domain.backup.BackupException
import com.leclaude.tableurplus.domain.backup.BackupRepository
import com.leclaude.tableurplus.domain.backup.ImportMode
import com.leclaude.tableurplus.domain.backup.ImportResult
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.testing.FreshAppRule
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Import de `counter-v3.json` dans la vraie base : compteurs retrouvés, ajoutés à part ou remplacés. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class CounterImportTest {

    @get:Rule
    val freshApp = FreshAppRule()

    private val sample = assertNotNull(javaClass.getResource("/backups/counter-v3.json")).readText()

    private val backups get() = GlobalContext.get().get<BackupRepository>()
    private val counters get() = GlobalContext.get().get<CounterRepository>()

    private suspend fun import(text: String, mode: ImportMode = ImportMode.MERGE) =
        backups.import(backups.check(text), mode)

    private suspend fun create(name: String, order: ScoreOrder) =
        counters.createCounter(Counter(0, name, "fox", order, CounterEnd.Manual)).getOrThrow()

    /** Nombre de parties de chaque compteur. */
    private suspend fun games() = counters.observeCounters().first().associate { it.counter.name to it.games }

    private suspend fun counter(name: String) =
        counters.observeCounters().first().map { it.counter }.single { it.name == name }

    @Test
    fun `counters and their games are added, an unknown icon is replaced`() = runBlocking {
        assertEquals(ImportResult(gamesAdded = 3, gamesSkipped = 0, playersAdded = 5), import(sample))
        assertEquals(mapOf("Belote" to 2, "Golf" to 1, "Tarot" to 0), games())
        assertEquals("four_leaf_clover", counter("Belote").icon)
        assertNotNull(PlayerIcons.find(counter("Golf").icon))
        assertEquals(ImportResult(gamesAdded = 0, gamesSkipped = 3, playersAdded = 0), import(sample))
        assertEquals(mapOf("Belote" to 2, "Golf" to 1, "Tarot" to 0), games())
    }

    @Test
    fun `the same name and order is the same counter, with the settings of the app`() = runBlocking {
        val id = create("BELOTE", ScoreOrder.HIGHEST_WINS)
        import(sample)
        assertEquals(mapOf("BELOTE" to 2, "Golf" to 1, "Tarot" to 0), games())
        assertEquals(Counter(id, "BELOTE", "fox", ScoreOrder.HIGHEST_WINS, CounterEnd.Manual), counter("BELOTE"))
    }

    @Test
    fun `the same name with the opposite order is added apart, once`() = runBlocking {
        create("Belote", ScoreOrder.LOWEST_WINS)
        val expected = mapOf("Belote" to 0, "Belote (2)" to 2, "Golf" to 1, "Tarot" to 0)
        import(sample)
        assertEquals(expected, games())
        assertEquals(ScoreOrder.HIGHEST_WINS, counter("Belote (2)").order)
        assertEquals(CounterEnd.Target(300), counter("Belote (2)").end)
        import(sample)
        assertEquals(expected, games())
    }

    @Test
    fun `a series goes to its own counter, even when both have the same name`() = runBlocking {
        create("Belote", ScoreOrder.LOWEST_WINS)
        import(sample)
        import(sample)
        val series = GlobalContext.get().get<SeriesRepository>().observeSeries().first()
        assertEquals(
            mapOf(
                PlayedGame(GameType.COUNTER, counter("Belote (2)").id) to 2,
                PlayedGame(GameType.COUNTER, counter("Golf").id) to 1,
            ),
            series.associate { it.game to it.gameIds.size },
        )
        assertEquals(setOf("Vacances"), series.map { it.name }.toSet())
    }

    @Test
    fun `replacing erases the counters of the app, even without a game`() = runBlocking {
        create("Yams", ScoreOrder.HIGHEST_WINS)
        create("Golf", ScoreOrder.HIGHEST_WINS)
        import(sample, ImportMode.REPLACE)
        assertEquals(mapOf("Belote" to 2, "Golf" to 1, "Tarot" to 0), games())
    }

    @Test
    fun `counters alone are worth a backup, which gives them back`() = runBlocking {
        assertFalse(backups.hasData())
        create("Yams", ScoreOrder.LOWEST_WINS)
        assertTrue(backups.hasData())
        val yams = counter("Yams")
        val text = backups.export()
        counters.deleteCounter(yams.id)
        import(text)
        assertEquals(yams.copy(id = 0), counter("Yams").copy(id = 0))
    }

    @Test
    fun `an export gives back the same counters and games`() = runBlocking {
        import(sample)
        val exported = BackupMapper.decode(backups.export())
        val original = BackupMapper.decode(sample)

        fun totals(file: BackupFile) = BackupMapper.games(file, player = ::PlayerId)
            .sortedBy { it.createdAt }.map { game -> game.places.values.toList() to game.finishedAt }
        assertEquals(totals(original), totals(exported))

        fun inherited(file: BackupFile) =
            file.counterGames.sortedBy { it.createdAt }.map { game -> game.rounds.map { it.inherited } }
        assertEquals(inherited(original), inherited(exported))
        assertTrue(inherited(exported).flatten().containsAll(listOf(true, false)))
        assertEquals(
            original.counters.map { it.name to it.createdAt },
            exported.counters.map { it.name to it.createdAt },
        )
        assertEquals(original.series.map { it.name to it.games.size }, exported.series.map { it.name to it.games.size })
    }

    /** Nom devenu celui d'un jeu depuis : le compteur et ses parties sont gardés, mais aucun nouveau ne le prend. */
    @Test
    fun `an old counter named like a newer game is kept`() = runBlocking {
        val old = sample.replaceFirst("\"name\": \"Golf\"", "\"name\": \"Skull King\"")
        assertEquals(3, import(old).gamesAdded)
        val expected = mapOf("Belote" to 2, "Skull King" to 1, "Tarot" to 0)
        assertEquals(expected, games())
        import(backups.export(), ImportMode.REPLACE)
        assertEquals(expected, games())
        val counter = counter("Skull King")
        assertTrue(counters.updateCounter(counter.copy(icon = "crown")).isSuccess)
        assertEquals("crown", counter("Skull King").icon)
        assertTrue(counters.updateCounter(counter.copy(name = "Tarot")).isFailure)
        assertTrue(counters.createCounter(counter.copy(id = 0, name = "skull king")).isFailure)
    }

    @Test
    fun `a damaged counter refuses the whole file`() {
        listOf(
            sample.replaceFirst("\"name\": \"Golf\"", "\"name\": \"belote\""),
            sample.replaceFirst("\"name\": \"Golf\"", "\"name\": \"Skyjo\""),
            sample.replaceFirst("\"name\": \"Golf\"", "\"name\": \" \""),
            sample.replaceFirst("\"id\": 32", "\"id\": 31"),
            sample.replaceFirst("\"order\": \"lowest\"", "\"order\": \"middle\""),
            // Deux fins, score de fin impossible, trop de manches.
            sample.replaceFirst("\"target\": 300,\n                \"rounds\": null", "\"target\": 300, \"rounds\": 3"),
            sample.replaceFirst("\"target\": 300", "\"target\": 100000"),
            sample.replaceFirst("\"rounds\": 3", "\"rounds\": 100"),
            // Compteur inconnu, score impossible, joueur en double ou absent.
            sample.replaceFirst("\"counter\": 32,", "\"counter\": 99,"),
            sample.replaceFirst("\"points\": 280", "\"points\": 10000"),
            sample.replaceFirst("\"player\": 12", "\"player\": 11"),
            sample.replaceFirst("\"player\": 12", "\"player\": 14"),
            // Série de la Belote rattachée au Golf.
            sample.replaceFirst(Regex("\"counter\": 31\\s+}"), "\"counter\": 32 }"),
        ).forEachIndexed { index, damaged ->
            assertTrue(damaged != sample, "Le fichier d'essai $index n'a pas été abîmé")
            val error =
                assertFailsWith<BackupException>("Fichier d'essai $index") { BackupMapper.decode(damaged) }.error
            assertEquals(BackupError.INVALID_CONTENT, error, "Fichier d'essai $index")
        }
    }
}
