package com.leclaude.tableurplus.data.interrupted

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.repository.GameRepository
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.component.get
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class PapayooInterruptedWriteTest : InterruptedWriteTest() {

    private val games by lazy { get<PapayooRepository>() }
    private val variants = PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.Fixed()))
    private val table get() = seats.take(3)

    private fun round(vararg points: Int, players: List<PlayerId> = table) =
        PapayooRoundInput(players.zip(points.toList()).toMap(), bets = mapOf(players[0] to points[0]))

    private suspend fun played(vararg rounds: PapayooRoundInput, target: Int = 350): Long {
        val id = games.createGame(PapayooGameSetup(table, variants), target)
        rounds.forEach { games.addRound(id, it) }
        return id
    }

    @Test
    fun `a new game`() = runBlocking<Unit> {
        failures.atEveryRow("Création") { games.createGame(PapayooGameSetup(table, variants), target = 350) }
    }

    @Test
    fun `the entry of a round, then the round`() = runBlocking {
        val id = played(round(100, 50, 100))
        val draft = PapayooRoundDraft(PapayooSuit.HEARTS, mapOf(table[0] to 20, table[1] to 30))
        failures.atEveryRow("Début de manche") { games.saveDraft(id, draft) }
        val entry = PapayooEntryDraft(trickPoints = table.associateWith { 40 }, papayooHolder = table[0])
        failures.atEveryRow("Saisie") { games.saveEntry(id, entry) }
        failures.atEveryRow("Manche ajoutée") { games.addRound(id, round(50, 100, 100)) }
    }

    @Test
    fun `the round that ends the game`() = runBlocking {
        val id = played(target = 150)
        failures.atEveryRow("Dernière manche") { games.addRound(id, round(50, 50, 150)) }
    }

    @Test
    fun `a corrected round, then deleted with the change that followed it`() = runBlocking {
        val id = played(round(100, 50, 100), round(50, 100, 100))
        failures.atEveryRow("Manche corrigée") { games.replaceLastRound(id, round(60, 90, 100)) }
        games.editGame(id, edit(target = 500))
        games.saveEntry(id, PapayooEntryDraft(trickPoints = mapOf(seats[3] to 40)))
        failures.atEveryRow("Manche supprimée") { games.deleteLastRound(id) }
    }

    @Test
    fun `an edited game`() = runBlocking {
        val id = played(round(100, 50, 100))
        games.saveDraft(id, PapayooRoundDraft(PapayooSuit.HEARTS, mapOf(table[0] to 20)))
        failures.atEveryRow("Partie modifiée") { games.editGame(id, edit(target = 500)) }
        failures.atEveryRow("Modification remplacée") { games.editGame(id, edit(target = 400)) }
    }

    /** Un joueur de plus, une autre cible. */
    private fun edit(target: Int) = PapayooGameEdit(
        players = seats,
        variants = variants,
        nextDealer = seats[1],
        dealerRotation = PapayooDealerRotation.CLOCKWISE,
        target = target,
        arrivals = mapOf(seats[3] to 80),
    )

    @Test
    fun `a game resumed or copied, then deleted`() = runBlocking<Unit> {
        val id = played(round(100, 50, 100), round(100, 50, 100), target = 200)
        failures.atEveryRow("Copie") { games.duplicateGame(id, newTarget = 400) }
        failures.atEveryRow("Reprise") { games.resumeGame(id, newTarget = 400) }
        failures.atEveryRow("Suppression") { get<GameRepository>().deleteGame(id) }
    }
}
