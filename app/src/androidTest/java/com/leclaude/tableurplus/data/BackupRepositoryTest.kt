package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.backup.BackupMapper
import com.leclaude.tableurplus.data.backup.DefaultBackupRepository
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultPapayooRepository
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.data.repository.DefaultSeriesRepository
import com.leclaude.tableurplus.data.repository.DefaultSkyjoRepository
import com.leclaude.tableurplus.domain.backup.ImportMode
import com.leclaude.tableurplus.domain.backup.ImportResult
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.series.SeriesChoice
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Export puis import dans une autre base : fusion (doublons ignorés, joueurs rapprochés par nom) et remplacement. */
@RunWith(AndroidJUnit4::class)
class BackupRepositoryTest {

    private class App(val database: TableurPlusDatabase, time: FakeTimeSource = FakeTimeSource()) {
        val players = DefaultPlayerRepository(database.playerDao(), time)
        val papayoo = DefaultPapayooRepository(database, time)
        val skyjo = DefaultSkyjoRepository(database, time)
        val series = DefaultSeriesRepository(database)
        val backup = DefaultBackupRepository(database, time)

        suspend fun names() = players.observePlayers().first().associate { it.id to it.name }

        /** Une partie de Papayoo d'une manche, une de Skyjo et sa copie. */
        suspend fun seed(vararg names: String): App {
            val seats = names.map { players.addPlayer(it, "fox").getOrThrow().id }
            val papayooId = papayoo.createGame(PapayooGameSetup(seats, PapayooVariants.NONE), target = 350)
            papayoo.addRound(papayooId, PapayooRoundInput(seats.zip(listOf(100, 150, 0)).toMap()))
            val skyjoId = skyjo.createGame(SkyjoGameSetup(seats, SkyjoGameMode.SKYJOBAR.settings))
            skyjo.addRound(skyjoId, SkyjoRoundInput(seats.zip(listOf(5, 30, 12)).toMap(), closer = seats[0]))
            skyjo.setKitUsed(skyjoId, seats[1], used = true)
            skyjo.duplicateGame(skyjoId, SkyjoGameEnd.RoundCount(4))
            series.setSeries(skyjoId, SeriesChoice(created = listOf("Réveillon")))
            return this
        }
    }

    private lateinit var source: App
    private lateinit var target: App

    @Before
    fun setUp() {
        source = App(inMemoryDatabase())
        target = App(inMemoryDatabase())
    }

    @After
    fun tearDown() {
        source.database.close()
        target.database.close()
    }

    @Test
    fun mergeAddsMissingGamesOnceAndMatchesPlayersByName() = runTest {
        val file = target.backup.check(source.seed("Camille", "Élodie", "Julie").backup.export())
        // Même joueuse : les majuscules accentuées ne comptent pas. Son icône reste la sienne.
        val _ = target.players.addPlayer("élodie", "trumpet").getOrThrow()

        assertEquals(ImportResult(3, 0, 2), target.backup.import(file, ImportMode.MERGE))
        val players = target.players.observePlayers().first()
        assertEquals(
            listOf("Camille" to "fox", "élodie" to "trumpet", "Julie" to "fox"),
            players.map { it.name to it.icon },
        )

        val names = target.names()
        val papayoo = target.papayoo.observeGames().first().single()
        assertEquals(listOf("Camille", "élodie", "Julie"), papayoo.setup.players.map { names[it] })
        assertEquals(listOf(100, 150, 0), papayoo.setup.players.map { papayoo.progress.totals[it] })

        val (copies, originals) = target.skyjo.observeGames().first().partition { it.sourceGameId != null }
        assertEquals(originals.single().id, copies.single().sourceGameId)
        assertEquals(listOf(true), copies.single().records.map { it.inherited })
        assertEquals(SkyjoGameEnd.RoundCount(4), copies.single().progress.setup.settings.end)
        assertEquals(listOf("élodie"), originals.single().usedKits.map { names[it] })

        assertEquals(setOf(originals.single().id), target.series.observeSeries().first().single().gameIds)

        assertEquals(ImportResult(0, 3, 0), target.backup.import(file, ImportMode.MERGE))
        assertEquals(1, target.series.observeSeries().first().size)
        assertEquals(2, target.skyjo.observeGames().first().size)
    }

    @Test
    fun replaceDeletesTheCurrentDataFirst() = runTest {
        val file = target.backup.check(source.seed("Camille", "Paul", "Julie").backup.export())
        target.seed("Hugo", "Inès", "Paul")
        assertEquals(ImportResult(3, 0, 3), target.backup.import(file, ImportMode.REPLACE))
        assertEquals(listOf("Camille", "Julie", "Paul"), target.names().values.toList())
        assertEquals(1, target.papayoo.observeGames().first().size)
        assertEquals(1, target.series.observeSeries().first().size)
        assertEquals(2, target.skyjo.observeGames().first().size)
    }

    @Test
    fun aMissingIconIsDrawnAndDataIsDetected() = runTest {
        assertFalse(target.backup.hasData())
        val text = source.seed("Camille", "Paul", "Julie").backup.export()
        val withoutIcons = text.replace(Regex("\"icon\": \"[a-z_]+\""), "\"icon\": null")
        target.backup.import(target.backup.check(withoutIcons), ImportMode.MERGE)
        assertTrue(target.players.observePlayers().first().all { PlayerIcons.find(it.icon) != null })
        assertTrue(target.backup.hasData())
    }
}
