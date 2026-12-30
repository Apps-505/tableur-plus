package com.leclaude.tableurplus.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.backup.BackupRepository
import com.leclaude.tableurplus.domain.backup.ImportMode
import com.leclaude.tableurplus.domain.backup.ImportResult
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SkullKingRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.FreshAppRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Une partie de chaque jeu, dans la vraie base : aucune ne manque dans la sauvegarde ni après l'import. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class BackupAllGamesTest {

    @get:Rule
    val freshApp = FreshAppRule()

    @Test
    fun `a backup holds the games of every kind`() = runBlocking {
        val koin = GlobalContext.get()
        val players = koin.get<PlayerRepository>()
        val seats = listOf("Camille", "Paul", "Julie").map { players.addPlayer(it, "fox").getOrThrow().id }
        koin.get<PapayooRepository>().createGame(PapayooGameSetup(seats, PapayooVariants.NONE), target = 350)
        koin.get<SkyjoRepository>().createGame(SkyjoGameSetup(seats, SkyjoGameMode.CLASSIC.settings))
        val counters = koin.get<CounterRepository>()
        val counterId = counters.createCounter(CounterGames.belote.copy(id = 0)).getOrThrow()
        counters.createGame(counterId, seats, CounterEnd.Target(1000))
        koin.get<SkullKingRepository>().createGame(SkullKingGameSetup(seats, seats.first()))
        val games = koin.get<AllGamesRepository>()
        assertEquals(GameType.entries, games.observeGames().first().map { it.type })

        val backups = koin.get<BackupRepository>()
        val backup = backups.check(backups.export())
        val all = GameType.entries.size
        assertEquals(all, backup.gameCount)
        assertEquals(ImportResult(0, all, 0), backups.import(backup, ImportMode.MERGE))
        assertEquals(ImportResult(all, 0, playersAdded = seats.size), backups.import(backup, ImportMode.REPLACE))
        assertEquals(GameType.entries, games.observeGames().first().map { it.type })
    }

    /** Les parties importées changent de numéro : une copie doit suivre celui de sa partie d'origine. */
    @Test
    fun `a copy still points to its original after an import`() = runBlocking {
        val koin = GlobalContext.get()
        val backups = koin.get<BackupRepository>()
        listOf("papayoo-v1", "skyjo-v1", "counter-v3", "skull_king-v4").forEach { name ->
            val sample = assertNotNull(javaClass.getResource("/backups/$name.json"), name).readText()
            backups.import(backups.check(sample), ImportMode.REPLACE)
            val games = koin.get<AllGamesRepository>().observeGames().first()
            val sources = games.mapNotNull { it.sourceGameId }
            assertTrue(sources.isNotEmpty(), name)
            assertTrue(games.map { it.id }.containsAll(sources), name)
        }
    }
}
