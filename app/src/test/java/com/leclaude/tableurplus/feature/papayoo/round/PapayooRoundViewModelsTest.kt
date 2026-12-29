package com.leclaude.tableurplus.feature.papayoo.round

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SampleGames.round
import com.leclaude.tableurplus.testing.assertReported
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PapayooRoundViewModelsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()

    private val players = FakePlayerRepository(SampleGames.players)
    private val games =
        FakePapayooRepository(initialGames = listOf(SampleGames.game(listOf(round(50, 50, 50, 50, 50)))))

    private fun handle(vararg args: Pair<String, Any>) = SavedStateHandle(mapOf("gameId" to 1L, *args))

    @Test
    fun `round start saves the suit and the bets as a draft`() {
        val viewModel = PapayooRoundStartViewModel(handle(), players, games, errors)
        viewModel.selectSuit(PapayooSuit.CLUBS)
        assertEquals(PapayooSuit.CLUBS, games.drafts.getValue(1).papayooSuit)
        viewModel.selectSuit(PapayooSuit.CLUBS)
        assertNull(games.drafts.getValue(1).papayooSuit)
        viewModel.setBet(ids[1], 30)
        viewModel.setBet(ids[2], 251)
        assertEquals(mapOf(ids[1] to 30), games.drafts.getValue(1).bets)
        viewModel.setBet(ids[1], null)
        assertTrue(games.drafts.getValue(1).bets.isEmpty())
    }

    @Test
    fun `rolling the die picks a suit`() {
        val viewModel = PapayooRoundStartViewModel(handle(), players, games, errors)
        viewModel.random = Random(seed = 3)
        viewModel.rollDie()
        assertNotNull(games.drafts.getValue(1).papayooSuit)
    }

    @Test
    fun `a new round is saved with the draft bets`() {
        PapayooRoundStartViewModel(handle(), players, games, errors).setBet(ids[0], 15)
        val viewModel = PapayooRoundEntryViewModel(handle(), players, games, errors)
        listOf(15, 52, 6, 169, 8).forEachIndexed { index, points -> viewModel.setTotal(ids[index], points.toString()) }
        viewModel.setPayooOneHolder(ids[4])
        val entry = assertNotNull(viewModel.uiState.value.entry)
        assertEquals(2, entry.roundNumber)
        assertEquals(0, entry.evaluation.score?.totalOf(ids[0]))
        viewModel.save()
        val saved = games.games.value.single().records
        assertEquals(2, saved.size)
        assertEquals(mapOf(ids[0] to 15), saved.last().input.bets)
        assertTrue(viewModel.uiState.value.entry!!.saved)
    }

    @Test
    fun `a failed save is reported, keeps the entry and can be retried`() {
        val viewModel = PapayooRoundEntryViewModel(handle(), players, games, errors)
        listOf(15, 52, 6, 169, 8).forEachIndexed { index, points -> viewModel.setTotal(ids[index], points.toString()) }
        viewModel.setPayooOneHolder(ids[4])
        games.failing = true
        viewModel.save()
        val failed = assertNotNull(viewModel.uiState.value.entry)
        assertTrue(failed.saveFailed)
        assertFalse(failed.saved || failed.saving)
        assertEquals("15", failed.form.totals[ids[0]])
        assertEquals(1, games.games.value.single().records.size)

        games.failing = false
        viewModel.save()
        val saved = assertNotNull(viewModel.uiState.value.entry)
        assertTrue(saved.saved)
        assertFalse(saved.saveFailed)
        assertEquals(2, games.games.value.single().records.size)
    }

    @Test
    fun `deleting the corrected round closes the screen`() = runTest {
        val correction = handle(PapayooRoundEntryViewModel.CORRECTION to true)
        val viewModel = PapayooRoundEntryViewModel(correction, players, games, errors)
        games.failing = true
        viewModel.deleteRound()
        errors.assertReported()
        assertFalse(assertNotNull(viewModel.uiState.value.entry).saved)
        assertEquals(1, games.games.value.single().records.size)
        games.failing = false
        viewModel.deleteRound()
        // La manche supprimée reste affichée jusqu'à la fermeture, même si c'était la seule.
        val entry = assertNotNull(viewModel.uiState.value.entry)
        assertTrue(entry.saved)
        assertEquals(1, entry.roundNumber)
        assertTrue(games.games.value.single().records.isEmpty())
        // Plus rien à corriger : une adresse gardée par le navigateur ramène à la partie.
        assertTrue(PapayooRoundEntryViewModel(correction, players, games, errors).uiState.value.closed)
    }

    @Test
    fun `a new round cannot delete the last one`() {
        PapayooRoundEntryViewModel(handle(), players, games, errors).deleteRound()
        assertEquals(1, games.games.value.single().records.size)
    }

    @Test
    fun `an entry that cannot be kept is reported`() = runTest {
        games.failing = true
        PapayooRoundStartViewModel(handle(), players, games, errors).setBet(ids[0], 15)
        errors.assertReported()
        val viewModel = PapayooRoundEntryViewModel(handle(), players, games, errors)
        viewModel.setTotal(ids[0], "15")
        errors.assertReported()
        assertEquals("15", viewModel.uiState.value.entry?.form?.totals?.get(ids[0]))
    }

    @Test
    fun `a round being entered is found again after leaving the screen`() {
        val viewModel = PapayooRoundEntryViewModel(handle(), players, games, errors)
        viewModel.setTotal(ids[0], "100")
        viewModel.setTotal(ids[1], "9")
        viewModel.setTotal(ids[1], "")
        viewModel.setPapayooHolder(ids[0])
        viewModel.setPayooOneHolder(ids[2])
        val quick = assertNotNull(PapayooRoundEntryViewModel(handle(), players, games, errors).uiState.value.entry).form
        assertEquals(PapayooEntryMode.TOTAL, quick.mode)
        assertEquals(mapOf(ids[0] to "100"), quick.totals)
        assertEquals(ids[0] to ids[2], quick.papayooHolder to quick.payooOneHolder)

        viewModel.setMode(PapayooEntryMode.DETAIL)
        viewModel.selectDetailPlayer(ids[3])
        viewModel.togglePayoo(20)
        viewModel.toggleDetailPapayoo()
        val detail =
            assertNotNull(PapayooRoundEntryViewModel(handle(), players, games, errors).uiState.value.entry).form
        assertEquals(PapayooEntryMode.DETAIL, detail.mode)
        assertEquals(mapOf(ids[3] to setOf(20)), detail.payoos)
        assertEquals(ids[3] to ids[3], detail.detailPapayooHolder to detail.detailPlayer)
        assertEquals(mapOf(ids[0] to "100"), detail.totals)
    }

    @Test
    fun `opening the entry screen saves nothing and a saved round leaves nothing behind`() {
        val viewModel = PapayooRoundEntryViewModel(handle(), players, games, errors)
        assertEquals(PapayooEntryDraft.EMPTY, games.games.value.single().entry)
        listOf(15, 52, 6, 169, 8).forEachIndexed { index, points -> viewModel.setTotal(ids[index], points.toString()) }
        viewModel.setPayooOneHolder(ids[4])
        assertFalse(games.games.value.single().entry.isEmpty)
        viewModel.save()
        assertEquals(2, games.games.value.single().records.size)
        viewModel.setTotal(ids[0], "99")
        assertEquals(PapayooEntryDraft.EMPTY, games.games.value.single().entry)
    }

    @Test
    fun `an unsaved correction is not kept`() {
        val viewModel = PapayooRoundEntryViewModel(handle("correction" to true), players, games, errors)
        viewModel.setTotal(ids[0], "40")
        assertEquals(PapayooEntryDraft.EMPTY, games.games.value.single().entry)
        assertEquals(50, games.games.value.single().records.single().input.trickPoints[ids[0]])
    }

    @Test
    fun `correcting a round starts from its saved values`() {
        val viewModel = PapayooRoundEntryViewModel(handle("correction" to true), players, games, errors)
        val entry = assertNotNull(viewModel.uiState.value.entry)
        assertTrue(entry.editing)
        assertEquals("50", entry.form.totals[ids[3]])
        viewModel.setTotal(ids[0], "40")
        viewModel.setTotal(ids[1], "-60,")
        viewModel.save()
        assertEquals(40, games.games.value.single().records.single().input.trickPoints[ids[0]])
    }

    @Test
    fun `correcting a round lets the bets be changed`() {
        val viewModel = PapayooRoundEntryViewModel(handle("correction" to true), players, games, errors)
        assertEquals(emptyMap(), viewModel.uiState.value.entry!!.form.bets)
        viewModel.setBet(ids[2], "5a0")
        assertEquals("50", viewModel.uiState.value.entry!!.form.bets!![ids[2]])
        viewModel.save()
        assertEquals(mapOf(ids[2] to 50), games.games.value.single().records.single().input.bets)
    }

    @Test
    fun `bets cannot be typed when entering a new round`() {
        val viewModel = PapayooRoundEntryViewModel(handle(), players, games, errors)
        viewModel.setBet(ids[2], "50")
        assertNull(viewModel.uiState.value.entry!!.form.bets)
    }
}
