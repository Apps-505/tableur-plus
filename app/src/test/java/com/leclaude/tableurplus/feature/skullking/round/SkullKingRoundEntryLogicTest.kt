package com.leclaude.tableurplus.feature.skullking.round

import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames.line
import com.leclaude.tableurplus.testing.SkullKingSampleGames.round
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Sixième manche de l'exemple de `REGLES.md`, avec 140, 100 et 60 points avant elle. */
class SkullKingRoundEntryLogicTest {

    private fun texts(vararg texts: String) = ids.zip(texts).toMap()

    private fun entered(bids: List<String>, tricks: List<String>, bonuses: List<String> = listOf("", "", "")) =
        SkullKingEntryForm(
            texts(*bids.toTypedArray()),
            true,
            texts(*tricks.toTypedArray()),
            texts(*bonuses.toTypedArray()),
        )

    private fun evaluate(
        form: SkullKingEntryForm,
        variants: SkullKingVariants = SkullKingVariants(),
        players: Int = 3,
    ) = SkullKingRoundEntryLogic.evaluate(
        form,
        SkullKingSampleGames.game(variants = variants, playerCount = players).setup.let { setup ->
            val totals = setup.players.zip(listOf(140, 100, 60)).toMap()
            SkullKingEntryRound(6, setup, cards = 6, dealer = ids[2 % players], starter = ids[0], totals = totals)
        },
    )

    @Test
    fun `a complete round shows each score and new total`() {
        val evaluation = evaluate(entered(listOf("2", "1", "4"), listOf("1", "1", "4"), listOf("", "20", "0")))
        val seats = evaluation.seats.values
        assertEquals(listOf<Int?>(-10, 40, 80), seats.map { it.result?.score })
        assertEquals(listOf<Int?>(130, 140, 140), seats.map { it.totalAfter })
        assertEquals(listOf(1, null, null), seats.map { it.gap })
        assertEquals(7, evaluation.totalBids)
        assertEquals(round(line(2, 1), line(1, 1, 20), line(4, 4)), evaluation.input)
    }

    @Test
    fun `missing and impossible numbers are told apart`() {
        val evaluation = evaluate(entered(listOf("7", "", "0"), listOf("1", "7", "")))
        assertEquals(setOf(ids[0]), evaluation.impossibleBids)
        assertEquals(setOf(ids[1]), evaluation.missingBids)
        assertEquals(setOf(ids[1]), evaluation.impossibleTricks)
        assertEquals(setOf(ids[2]), evaluation.missingTricks)
        assertFalse(evaluation.bidsReady)
        assertNull(evaluation.input)
        assertTrue(evaluate(entered(listOf("6", "0", "0"), listOf("", "", ""))).bidsReady)
    }

    @Test
    fun `the tricks must add up, too many being told at once`() {
        val bids = listOf("2", "1", "4")
        assertFalse(evaluate(entered(bids, listOf("2", "", ""))).wrongTotal)
        assertTrue(evaluate(entered(bids, listOf("6", "1", ""))).wrongTotal)
        val short = evaluate(entered(bids, listOf("1", "0", "4")))
        assertTrue(short.wrongTotal)
        assertNull(short.input)
        // Un pli détruit : il en faut un de moins.
        val variants = SkullKingVariants(kraken = true, whiteWhale = true)
        val lost = evaluate(entered(bids, listOf("1", "0", "4")).copy(krakenTrick = true), variants)
        assertEquals(5, lost.expectedTricks)
        assertFalse(lost.wrongTotal)
        assertTrue(assertNotNull(lost.input).krakenTrick)
        val both = entered(bids, listOf("1", "0", "4")).copy(krakenTrick = true, whaleTrick = true)
        assertTrue(evaluate(both, variants).wrongTotal)
    }

    @Test
    fun `with two players the ghost takes the other tricks`() {
        val evaluation = evaluate(entered(listOf("2", "1"), listOf("2", "1")), players = 2)
        assertEquals(3, evaluation.ghostTricks)
        assertNotNull(evaluation.input)
        assertEquals(0, evaluate(entered(listOf("2", "1"), listOf("2", "")), players = 2).ghostTricks)
        assertTrue(evaluate(entered(listOf("2", "1"), listOf("6", "1")), players = 2).wrongTotal)
    }

    @Test
    fun `an impossible bonus is reported, a hidden one does not count`() {
        val wrong = evaluate(entered(listOf("2", "1", "3"), listOf("2", "1", "3"), listOf("15", "250", "240")))
        assertEquals(setOf(ids[0], ids[1]), wrong.wrongBonuses)
        assertNull(wrong.input)
        assertNull(wrong.seats.getValue(ids[0]).result)
        // Mise ratée : le bonus tapé avant ne compte plus.
        val missed = evaluate(entered(listOf("2", "1", "3"), listOf("1", "2", "3"), listOf("20", "20", "")))
        assertEquals(round(line(2, 1), line(1, 2), line(3, 3)), missed.input)
    }

    @Test
    fun `a bonus is asked only when one is possible`() {
        val form = entered(listOf("0", "2", "3"), listOf("0", "1", "3"))

        fun asked(variants: SkullKingVariants) = evaluate(form, variants).seats.values.map { it.canHaveBonus }
        assertEquals(listOf(false, false, true), asked(SkullKingVariants()))
        assertEquals(listOf(true, false, true), asked(SkullKingVariants(loot = true)))
        assertEquals(listOf(false, true, true), asked(SkullKingVariants(keptBonus = true)))
    }

    @Test
    fun `an impossible number is not kept, everything else is`() {
        val form = SkullKingEntryForm(
            bids = texts("2", "7", ""),
            bidsConfirmed = true,
            tricks = texts("6", "", "8"),
            bonuses = texts("", "20", "15"),
            krakenTrick = true,
        )
        val draft = SkullKingRoundEntryLogic.draft(form, cards = 6)
        val expected = SkullKingRoundDraft(
            bids = mapOf(ids[0] to 2),
            bidsConfirmed = true,
            tricks = mapOf(ids[0] to 6),
            bonuses = mapOf(ids[1] to 20, ids[2] to 15),
            krakenTrick = true,
        )
        assertEquals(expected, draft)
        assertEquals(draft, SkullKingRoundEntryLogic.draft(SkullKingRoundEntryLogic.form(draft), cards = 6))
        val whale = SkullKingRoundDraft(whaleTrick = true)
        assertEquals(whale, SkullKingRoundEntryLogic.draft(SkullKingRoundEntryLogic.form(whale), cards = 6))
    }

    @Test
    fun `correcting shows the recorded round, without its empty bonuses`() {
        val input = round(line(2, 1), line(1, 1, 20), line(4, 3)).copy(whaleTrick = true)
        val form = SkullKingRoundEntryLogic.form(SkullKingRoundRecord(6, input))
        assertEquals(mapOf(ids[1] to "20"), form.bonuses)
        assertTrue(form.bidsConfirmed)
        assertEquals(input, evaluate(form, SkullKingVariants(whiteWhale = true)).input)
    }

    @Test
    fun `the keys stay within the limits and on their step`() {
        val tricks = SkullKingStepperRules(max = 6)
        assertEquals(listOf("0", "0", "4", "6"), listOf("", "0", "5", "9").map { tricks.step(it, -1) })
        assertEquals(listOf("1", "1", "6", "6"), listOf("", "0", "5", "6").map { tricks.step(it, 1) })
        val bonus = SkullKingStepperRules(max = 240, step = 10)
        assertEquals(listOf("0", "0", "10", "10"), listOf("", "10", "15", "20").map { bonus.step(it, -1) })
        assertEquals(listOf("10", "20", "20", "240"), listOf("", "10", "15", "240").map { bonus.step(it, 1) })
    }

    @Test
    fun `only three digits are kept, without a useless zero`() {
        val rules = SkullKingStepperRules(max = 6)
        assertEquals(listOf("", "0", "0", "20", "123"), listOf("a-", "0", "00", "020", "1234").map { rules.clean(it) })
    }
}
