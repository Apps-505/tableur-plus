package com.leclaude.tableurplus.feature.papayoo.editgame

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariantChoice
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooEditError
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.round
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PapayooEditGameLogicTest {

    private val max = Player(PlayerId(6), "Max", "guitar")
    private val players = SampleGames.players + max
    private val ids = SampleGames.ids

    /** Camille 35, Paul 45, Julie 60, Sam 75, Léa 25 : moyenne 48. */
    private val game = SampleGames.game(listOf(round(45, 45, 60, 75, 25, payooOne = 0)))

    @Test
    fun `the form starts from the game as it is and saving it unchanged changes nothing`() {
        val form = PapayooEditGameLogic.initialForm(game)
        assertEquals(ids, form.seated)
        assertEquals("350", form.target)
        val ui = PapayooEditGameLogic.map(form, game, players)
        assertEquals(2, ui.nextRound)
        assertEquals(listOf(max), ui.available)
        assertTrue(ui.canSave)
        assertFalse(ui.roundStarted)
        assertEquals(PapayooEditGameLogic.toEdit(form, game)?.players, ids)
    }

    @Test
    fun `an arriving player gets the average by default and the minimum target follows`() {
        val form = PapayooEditGameLogic.initialForm(game).let { it.copy(seated = it.seated + max.id) }
        val ui = PapayooEditGameLogic.map(form, game, players)
        val seat = ui.seats.last()
        assertTrue(seat.arriving)
        assertEquals("48", seat.arrivalText)
        assertEquals(mapOf(max.id to 48), assertNotNull(PapayooEditGameLogic.toEdit(form, game)).arrivals)
        val high = form.copy(arrivals = mapOf(max.id to "400"))
        assertEquals(401, PapayooEditGameLogic.map(high, game, players).minimumTarget)
        assertEquals(listOf(PapayooEditError.TargetTooLow(401)), PapayooEditGameLogic.map(high, game, players).errors)
    }

    @Test
    fun `removing the dealer asks for a new one and a started round is erased unless only variants or target change`() {
        val started = game.copy(draft = PapayooRoundDraft(PapayooSuit.SPADES))
        val form = PapayooEditGameLogic.initialForm(started)
        val withoutDealer = form.copy(seated = form.seated - form.dealer!!, dealer = null)
        assertNull(PapayooEditGameLogic.toEdit(withoutDealer, started))
        assertTrue(PapayooEditError.DealerAbsent in PapayooEditGameLogic.map(withoutDealer, started, players).errors)

        val variants =
            form.copy(variantChoice = PapayooVariantChoice(enabled = false, variants = form.variantChoice.variants))
        assertFalse(PapayooEditGameLogic.map(variants, started, players).erasesDraft)
        assertFalse(PapayooEditGameLogic.map(form.copy(target = "500"), started, players).erasesDraft)
        val reordered = form.copy(seated = form.seated.reversed())
        assertTrue(PapayooEditGameLogic.map(reordered, started, players).erasesDraft)
    }
}
