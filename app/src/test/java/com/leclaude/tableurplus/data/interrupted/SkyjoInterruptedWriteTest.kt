package com.leclaude.tableurplus.data.interrupted

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.repository.GameRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEdit
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.component.get
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class SkyjoInterruptedWriteTest : InterruptedWriteTest() {

    private val games by lazy { get<SkyjoRepository>() }
    private val settings = SkyjoGameSettings(variants = SkyjoVariants(rescueKit = true))
    private val table get() = seats.take(3)

    private fun round(vararg cards: Int) = SkyjoRoundInput(table.zip(cards.toList()).toMap(), closer = table[0])

    private suspend fun played(vararg rounds: SkyjoRoundInput): Long {
        val id = games.createGame(SkyjoGameSetup(table, settings))
        rounds.forEach { games.addRound(id, it) }
        return id
    }

    /** Un joueur de plus, une autre limite. */
    private fun edit(limit: Int) =
        SkyjoGameEdit(seats, settings.copy(end = SkyjoGameEnd.PointLimit(limit)), mapOf(seats[3] to 20))

    @Test
    fun `a new game`() = runBlocking<Unit> {
        failures.atEveryRow("Création") { games.createGame(SkyjoGameSetup(table, settings)) }
    }

    @Test
    fun `the entry of a round, then the round`() = runBlocking {
        val id = played(round(5, 30, 12))
        val draft = SkyjoRoundDraft(mapOf(table[0] to 4, table[1] to 8), closer = table[0])
        failures.atEveryRow("Saisie") { games.saveDraft(id, draft) }
        failures.atEveryRow("Kit utilisé") { games.setKitUsed(id, table[1], used = true) }
        failures.atEveryRow("Manche ajoutée") { games.addRound(id, round(4, 8, 15)) }
    }

    @Test
    fun `the round that ends the game`() = runBlocking {
        val id = played()
        failures.atEveryRow("Dernière manche") { games.addRound(id, round(5, 120, 12)) }
    }

    @Test
    fun `a corrected round, then deleted with the change that followed it`() = runBlocking {
        val id = played(round(5, 30, 12), round(4, 8, 15))
        games.setKitUsed(id, table[2], used = true)
        failures.atEveryRow("Manche corrigée") { games.replaceLastRound(id, round(4, 9, 15)) }
        games.editGame(id, edit(limit = 150))
        failures.atEveryRow("Manche supprimée") { games.deleteLastRound(id) }
    }

    @Test
    fun `an edited game`() = runBlocking {
        val id = played(round(5, 30, 12))
        failures.atEveryRow("Partie modifiée") { games.editGame(id, edit(limit = 150)) }
        failures.atEveryRow("Modification remplacée") { games.editGame(id, edit(limit = 200)) }
    }

    @Test
    fun `a game resumed or copied, then deleted`() = runBlocking<Unit> {
        val id = played(round(5, 30, 12), round(4, 80, 15))
        failures.atEveryRow("Copie") { games.duplicateGame(id, SkyjoGameEnd.PointLimit(150)) }
        failures.atEveryRow("Reprise") { games.resumeGame(id, SkyjoGameEnd.PointLimit(150)) }
        failures.atEveryRow("Suppression") { get<GameRepository>().deleteGame(id) }
    }
}
