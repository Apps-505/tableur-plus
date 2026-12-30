package com.leclaude.tableurplus.feature.skullking.round

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames.line
import com.leclaude.tableurplus.testing.SkullKingSampleGames.round
import com.leclaude.tableurplus.testing.assertReported
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SkullKingRoundEntryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()
    private val repository = FakeSkullKingRepository(listOf(SkullKingSampleGames.game(SkullKingSampleGames.fiveRounds)))
    private val game: SkullKingSavedGame get() = repository.games.value.single()

    private fun viewModel(correction: Boolean = false) = SkullKingRoundEntryViewModel(
        SavedStateHandle(mapOf("gameId" to 1L, "correction" to correction)),
        FakePlayerRepository(SampleGames.players),
        repository,
        errors,
    )

    private val SkullKingRoundEntryViewModel.entry get() = assertNotNull(uiState.value.entry)

    private fun SkullKingRoundEntryViewModel.bid(vararg bids: Int) =
        bids.forEachIndexed { index, bid -> setBid(ids[index], bid.toString()) }

    private fun SkullKingRoundEntryViewModel.take(vararg tricks: Int) =
        tricks.forEachIndexed { index, won -> setTricks(ids[index], won.toString()) }

    @Test
    fun `the bids come first, then the tricks and bonuses are added`() {
        val viewModel = viewModel()
        val round = viewModel.entry.round
        assertEquals(listOf(6, 6), listOf(round.number, round.cards))
        assertEquals(listOf(ids[2], ids[0]), listOf(round.dealer, round.starter))
        assertEquals(listOf<Int?>(140, 100, 60), ids.take(3).map { round.totals[it] })
        viewModel.bid(2, 1)
        viewModel.confirmBids(true)
        assertFalse(viewModel.entry.form.bidsConfirmed)
        viewModel.setBid(ids[2], "4")
        viewModel.confirmBids(true)
        assertTrue(viewModel.entry.form.bidsConfirmed)

        viewModel.take(1, 1, 3)
        viewModel.save()
        assertEquals(5, game.records.size)
        viewModel.setTricks(ids[2], "4")
        viewModel.setBonus(ids[1], "20")
        viewModel.save()
        assertTrue(viewModel.entry.saved)
        assertEquals(round(line(2, 1), line(1, 1, 20), line(4, 4)), game.records.last().input)
        assertEquals(listOf<Int?>(130, 140, 140), ids.take(3).map { game.progress.totals[it] })
        // Un second appui n'ajoute rien.
        viewModel.save()
        assertEquals(6, game.records.size)
    }

    @Test
    fun `everything entered is found again, then erased once validated`() {
        val first = viewModel()
        first.bid(2, 1, 4)
        assertEquals(SkullKingRoundDraft(bids = ids.zip(listOf(2, 1, 4)).toMap()), game.draft)
        first.confirmBids(true)
        first.setTricks(ids[0], "1")
        first.setBonus(ids[1], "20")
        val again = viewModel()
        assertEquals(first.entry.form, again.entry.form)
        again.confirmBids(false)
        assertFalse(viewModel().entry.form.bidsConfirmed)
        again.confirmBids(true)
        again.take(1, 1, 4)
        again.save()
        assertEquals(SkullKingRoundDraft.EMPTY, game.draft)
        assertEquals(SkullKingEntryForm(), viewModel().entry.form)
    }

    @Test
    fun `a trick lost to the Kraken or the whale is recorded`() {
        repository.games.value = listOf(SkullKingSampleGames.game(variants = SkullKingSampleGames.allVariants))
        val viewModel = viewModel()
        viewModel.bid(1, 0, 1)
        viewModel.confirmBids(true)
        viewModel.take(0, 0, 0)
        assertFalse(viewModel.entry.canSave)
        viewModel.setLostTrick(SkullKingVariant.KRAKEN, true)
        assertTrue(viewModel.entry.canSave && game.draft.krakenTrick)
        viewModel.setLostTrick(SkullKingVariant.KRAKEN, false)
        viewModel.setLostTrick(SkullKingVariant.WHITE_WHALE, true)
        viewModel.save()
        val input = game.records.single().input
        assertEquals(listOf(false, true), listOf(input.krakenTrick, input.whaleTrick))
    }

    @Test
    fun `a failed save is reported, keeps the entry and can be retried`() {
        val viewModel = viewModel()
        viewModel.bid(2, 1, 4)
        viewModel.confirmBids(true)
        viewModel.take(1, 1, 4)
        repository.failing = true
        viewModel.save()
        assertTrue(viewModel.entry.saveFailed)
        assertFalse(viewModel.entry.saved || viewModel.entry.saving)
        assertEquals("4", viewModel.entry.form.tricks[ids[2]])
        repository.failing = false
        // La saisie est de nouveau gardée au fil de la frappe.
        viewModel.setBonus(ids[2], "10")
        assertEquals(mapOf(ids[2] to 10), game.draft.bonuses)
        viewModel.save()
        assertTrue(viewModel.entry.saved)
        assertFalse(viewModel.entry.saveFailed)
    }

    @Test
    fun `an entry that cannot be kept is reported`() = runTest {
        val viewModel = viewModel()
        repository.failing = true
        viewModel.setBid(ids[0], "2")
        errors.assertReported()
        assertEquals("2", viewModel.entry.form.bids[ids[0]])
    }

    @Test
    fun `a round waits for the entry being kept, which would come back in the next one`() {
        val viewModel = viewModel()
        val slow = CompletableDeferred<Unit>()
        viewModel.bid(2, 1, 4)
        viewModel.confirmBids(true)
        viewModel.take(1, 1)
        repository.beforeDraft = { slow.await() }
        viewModel.setTricks(ids[2], "4")
        viewModel.save()
        assertTrue(viewModel.entry.saving)
        slow.complete(Unit)
        assertTrue(viewModel.entry.saved)
        assertEquals(6, game.records.size)
        assertEquals(SkullKingRoundDraft.EMPTY, game.draft)
    }

    @Test
    fun `correcting starts from the tricks of the last round, bids included`() {
        val viewModel = viewModel(correction = true)
        val entry = viewModel.entry
        assertTrue(entry.correcting && entry.form.bidsConfirmed)
        assertEquals(5, entry.round.number)
        assertEquals(listOf<Int?>(90, 40, 70), ids.take(3).map { entry.round.totals[it] })
        viewModel.confirmBids(false)
        viewModel.setBid(ids[2], "2")
        viewModel.confirmBids(true)
        assertEquals(SkullKingRoundDraft.EMPTY, game.draft)
        viewModel.save()
        assertEquals(5, game.records.size)
        assertEquals(line(2, 2), game.records.last().input.players[ids[2]])
        assertEquals(110, game.progress.totals[ids[2]])
    }

    @Test
    fun `deleting the corrected round closes the screen`() = runTest {
        repository.games.value = listOf(SkullKingSampleGames.game(SkullKingSampleGames.fiveRounds.take(1)))
        val viewModel = viewModel(correction = true)
        repository.failing = true
        viewModel.deleteRound()
        errors.assertReported()
        assertFalse(viewModel.entry.saved || viewModel.entry.saving)
        repository.failing = false
        viewModel.deleteRound()
        assertTrue(viewModel.entry.saved && game.records.isEmpty())
        // Plus rien à corriger : une adresse gardée par le navigateur ramène à la partie.
        assertTrue(viewModel(correction = true).uiState.value.closed)
    }

    @Test
    fun `a new round cannot delete the last one`() {
        viewModel().deleteRound()
        assertEquals(5, game.records.size)
    }
}
