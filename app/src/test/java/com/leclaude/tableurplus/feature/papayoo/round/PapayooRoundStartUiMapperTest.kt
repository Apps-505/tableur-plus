package com.leclaude.tableurplus.feature.papayoo.round

import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.round
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PapayooRoundStartUiMapperTest {

    @Test
    fun `second round of a progressive rotation passes two seats to the left`() {
        val game = SampleGames.game(listOf(round(20, 45, 60, 100, 25)))
        val ui = PapayooRoundStartUiMapper.map(game, SampleGames.players)
        assertEquals(2, ui.roundNumber)
        assertEquals("Sam", ui.dealer)
        assertEquals(PapayooPassDirection.LeftPlus(1), ui.direction)
        assertEquals(PapayooPassDirection.LeftPlus(2), ui.nextDirection)
        assertEquals(4, ui.cardsToPass)
        assertEquals("Julie", ui.passes.first().to.name)
        assertTrue(ui.betsEnabled)
    }

    @Test
    fun `the last round of the cycle has no pass`() {
        val game = SampleGames.game(List(4) { round(50, 50, 50, 50, 50) })
        val ui = PapayooRoundStartUiMapper.map(game, SampleGames.players)
        assertEquals(PapayooPassDirection.None, ui.direction)
        assertTrue(ui.passes.isEmpty())
        assertEquals(PapayooPassDirection.Left, ui.nextDirection)
    }

    @Test
    fun `left-right rotation names the right neighbour and the draft is shown`() {
        val base = SampleGames.game(listOf(round(50, 50, 50, 50, 50)))
        val variants = base.setup.variants.copy(passRotation = PapayooPassRotation.LeftRight())
        val game = base.copy(
            setup = base.setup.copy(variants = variants),
            draft = PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS, bets = mapOf(SampleGames.ids[0] to 15)),
        )
        val ui = PapayooRoundStartUiMapper.map(game, SampleGames.players)
        assertEquals(PapayooPassDirection.Right, ui.direction)
        assertEquals(PapayooSuit.HEARTS, ui.papayooSuit)
        assertEquals(mapOf(SampleGames.ids[0] to 15), ui.bets)
    }
}
