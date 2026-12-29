package com.leclaude.tableurplus.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.testing.FreshAppRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Début de manche déjà saisi quand la suppression de la dernière manche annule le changement de variantes. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class PapayooDraftAfterDeletionTest : KoinComponent {

    @get:Rule
    val freshApp = FreshAppRule()

    private val games by lazy { get<PapayooRepository>() }
    private val withBets = PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.Fixed()))

    /** Une manche jouée avec [before], puis passage à [after] et début de la manche suivante, avec un pari. */
    private suspend fun started(before: PapayooVariants, after: PapayooVariants): Pair<Long, PapayooRoundInput> {
        val seats = listOf("Camille", "Paul", "Julie")
            .map { get<PlayerRepository>().addPlayer(it, "fox").getOrThrow().id }
        val id = games.createGame(PapayooGameSetup(seats, before), target = 350)
        val round = PapayooRoundInput(seats.zip(listOf(100, 100, 50)).toMap())
        games.addRound(id, round)
        games.editGame(
            id,
            PapayooGameEdit(
                players = seats,
                variants = after,
                nextDealer = seats[1],
                dealerRotation = PapayooDealerRotation.CLOCKWISE,
                target = 350,
                arrivals = emptyMap(),
            ),
        )
        games.saveDraft(id, PapayooRoundDraft(PapayooSuit.HEARTS, mapOf(seats[0] to 60)))
        return id to round
    }

    private suspend fun storedBets(id: Long) =
        assertNotNull(get<TableurPlusDatabase>().papayooDao().get(id)).draftBets.map { it.bet }

    @Test
    fun `bets go away with the variant, and the round can be played`() = runBlocking {
        val (id, round) = started(before = PapayooVariants.NONE, after = withBets)
        games.deleteLastRound(id)
        val draft = assertNotNull(games.observeGame(id).first()).draft
        assertEquals(PapayooRoundDraft(PapayooSuit.HEARTS), draft)
        assertEquals(emptyList(), storedBets(id))
        // La manche se valide avec les paris affichés, donc aucun.
        games.addRound(id, round.copy(bets = draft.bets))
        assertEquals(1, assertNotNull(games.observeGame(id).first()).records.size)
    }

    @Test
    fun `bets stay when the variant was already active`() = runBlocking {
        val (id, _) = started(before = withBets, after = withBets.copy(grandSlam = true))
        games.deleteLastRound(id)
        assertEquals(listOf(60), storedBets(id))
        assertEquals(PapayooSuit.HEARTS, assertNotNull(games.observeGame(id).first()).draft.papayooSuit)
    }
}
