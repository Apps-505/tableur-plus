package com.leclaude.tableurplus.data.interrupted

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.backup.BackupRepository
import com.leclaude.tableurplus.domain.backup.ImportMode
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.series.SeriesChoice
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.component.get
import org.robolectric.annotation.Config
import kotlin.test.assertNotNull

/** Restauration d'une sauvegarde et rangement dans les séries. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class BackupInterruptedWriteTest : InterruptedWriteTest() {

    private suspend fun aGame(): Long {
        val games = get<SkyjoRepository>()
        val id = games.createGame(SkyjoGameSetup(seats, SkyjoGameMode.CLASSIC.settings))
        games.addRound(id, SkyjoRoundInput(seats.associateWith { 5 }, closer = seats[0]))
        return id
    }

    /** Sauvegardes figées. */
    private fun sample(name: String) =
        get<BackupRepository>().check(assertNotNull(javaClass.getResource("/backups/$name"), name).readText())

    @Test
    fun `a restored backup, added to the games or in their place`() = runBlocking<Unit> {
        get<SeriesRepository>().setSeries(aGame(), SeriesChoice(created = listOf("Réveillon")))
        val backups = get<BackupRepository>()
        failures.atEveryRow("Fusion, Papayoo") { backups.import(sample("papayoo-v2.json"), ImportMode.MERGE) }
        failures.atEveryRow("Remplacement, Skyjo") { backups.import(sample("skyjo-v1.json"), ImportMode.REPLACE) }
        failures.atEveryRow("Remplacement, Skull King") {
            backups.import(sample("skull_king-v4.json"), ImportMode.REPLACE)
        }
        failures.atEveryRow("Remplacement, Papayoo") { backups.import(sample("papayoo-v1.json"), ImportMode.REPLACE) }
    }

    @Test
    fun `the series of a game`() = runBlocking {
        val series = get<SeriesRepository>()
        val game = aGame()
        failures.atEveryRow("Série créée") { series.setSeries(game, SeriesChoice(created = listOf("Réveillon"))) }
        failures.atEveryRow("Série changée") { series.setSeries(game, SeriesChoice(created = listOf("Vacances"))) }
        val vacation = series.observeSeries().first().single().id
        val others = setOf(aGame(), aGame())
        failures.atEveryRow("Parties ajoutées") { series.addGames(vacation, others) }
        val alone = aGame()
        series.setSeries(alone, SeriesChoice(created = listOf("Noël")))
        val christmas = series.observeSeries().first().single { it.name == "Noël" }.id
        failures.atEveryRow("Dernière partie retirée, et sa série") { series.removeGame(christmas, alone) }
    }
}
