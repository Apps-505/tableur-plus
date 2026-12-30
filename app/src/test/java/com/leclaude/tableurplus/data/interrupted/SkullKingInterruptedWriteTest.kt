package com.leclaude.tableurplus.data.interrupted

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.repository.GameRepository
import com.leclaude.tableurplus.domain.repository.SkullKingRepository
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.component.get
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class SkullKingInterruptedWriteTest : InterruptedWriteTest() {

    private val games by lazy { get<SkullKingRepository>() }
    private val table get() = seats.take(3)

    private fun round(vararg bids: Int, winner: Int = 0, cards: Int) = SkullKingRoundInput(
        table.mapIndexed { index, player ->
            player to SkullKingPlayerRound(bids[index], if (index == winner) cards else 0)
        }.toMap(),
    )

    private suspend fun played(rounds: Int): Long {
        val id = games.createGame(SkullKingGameSetup(table, firstDealer = table.last()))
        (1..rounds).forEach { games.addRound(id, round(it, 0, 1, cards = it)) }
        return id
    }

    @Test
    fun `a new game`() = runBlocking<Unit> {
        failures.atEveryRow("Création") { games.createGame(SkullKingGameSetup(table, table.first())) }
    }

    @Test
    fun `the entry of a round, then the round that ends the game`() = runBlocking {
        val id = played(9)
        val draft = SkullKingRoundDraft(bids = table.associateWith { 1 }, bidsConfirmed = true, krakenTrick = true)
        failures.atEveryRow("Saisie") { games.saveDraft(id, draft) }
        failures.atEveryRow("Dernière manche") { games.addRound(id, round(10, 0, 1, cards = 10)) }
    }

    @Test
    fun `a corrected round, then deleted with the entry of the next one`() = runBlocking {
        val id = played(2)
        failures.atEveryRow("Manche corrigée") { games.replaceLastRound(id, round(1, 1, 2, winner = 2, cards = 2)) }
        games.saveDraft(id, SkullKingRoundDraft(bids = table.associateWith { 3 }))
        failures.atEveryRow("Manche supprimée") { games.deleteLastRound(id) }
    }

    @Test
    fun `a full game copied or resumed, then its extra round deleted`() = runBlocking {
        val id = played(10)
        failures.atEveryRow("Copie") { games.duplicateGame(id) }
        failures.atEveryRow("Reprise") { games.resumeGame(id) }
        failures.atEveryRow("Départage") { games.addRound(id, round(10, 0, 1, cards = 10)) }
        failures.atEveryRow("Départage supprimé") { games.deleteLastRound(id) }
        failures.atEveryRow("Suppression") { get<GameRepository>().deleteGame(id) }
    }
}
