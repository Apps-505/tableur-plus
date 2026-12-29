package com.leclaude.tableurplus.feature.papayoo.round

import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRevenge
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRevengeTaken
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundError
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PapayooRoundEntryLogicTest {

    private val variants = SampleGames.variants

    private fun totals(vararg points: Int) = ids.zip(points.map(Int::toString)).toMap()

    @Test
    fun `total mode needs every total`() {
        val form = PapayooRoundEntryForm(totals = totals(15, 52, 6, 169).toMap())
        val evaluation = PapayooRoundEntryLogic.evaluate(form, ids, variants, null, emptyMap())
        assertNull(evaluation.input)
        assertEquals(8, evaluation.remaining)
        assertEquals(mapOf(ids[4] to 8), evaluation.suggestions)
    }

    @Test
    fun `total mode scores the round with bets and payoo one`() {
        val form =
            PapayooRoundEntryForm(totals = totals(15, 52, 6, 169, 8), payooOneHolder = ids[4], papayooHolder = ids[3])
        val bets = mapOf(ids[0] to 15, ids[2] to 0, ids[4] to 8)
        val evaluation = PapayooRoundEntryLogic.evaluate(form, ids, variants, null, bets)
        val score = assertNotNull(evaluation.score)
        assertEquals(listOf(0, 52, 26, 169, -10), ids.map { score.totalOf(it) })
    }

    @Test
    fun `missing payoo one holder is reported`() {
        val form = PapayooRoundEntryForm(totals = totals(50, 50, 50, 50, 50))
        val evaluation = PapayooRoundEntryLogic.evaluate(form, ids, variants, null, emptyMap())
        assertEquals(listOf<PapayooRoundError>(PapayooRoundError.PayooOneHolderMissing), evaluation.errors)
        assertNull(evaluation.score)
    }

    @Test
    fun `both cards for a player with 40 points are reported`() {
        val form =
            PapayooRoundEntryForm(totals = totals(40, 50, 50, 50, 60), payooOneHolder = ids[0], papayooHolder = ids[0])
        val evaluation = PapayooRoundEntryLogic.evaluate(form, ids, variants, null, emptyMap())
        assertEquals(listOf<PapayooRoundError>(PapayooRoundError.BothCardsWithoutPoints(ids[0])), evaluation.errors)
        assertNull(evaluation.score)
    }

    @Test
    fun `detail mode counts ticked payoos and the papayoo`() {
        var form = PapayooRoundEntryForm(mode = PapayooEntryMode.DETAIL)
        val owners = mapOf(
            0 to listOf(15),
            1 to listOf(4, 6, 8, 10, 13, 17),
            3 to listOf(2, 3, 5, 9, 11, 12, 14, 16, 18, 19, 20),
            4 to listOf(1, 7),
        )
        owners.forEach { (seat, cards) ->
            cards.forEach { form = PapayooRoundEntryLogic.togglePayoo(form, ids[seat], it) }
        }
        val incomplete = PapayooRoundEntryLogic.evaluate(form, ids, variants, null, emptyMap())
        assertNull(incomplete.input)
        assertEquals(40, incomplete.remaining)
        assertEquals(emptyMap(), incomplete.suggestions)
        form = form.copy(detailPapayooHolder = ids[3])
        val evaluation = PapayooRoundEntryLogic.evaluate(form, ids, variants, null, emptyMap())
        val input = assertNotNull(evaluation.input)
        assertEquals(listOf(15, 58, 0, 169, 8), ids.map { input.trickPoints.getValue(it) })
        assertEquals(ids[4], input.payooOneHolder)
        assertEquals(ids[3], input.papayooHolder)
    }

    @Test
    fun `a payoo taken by another player cannot be ticked`() {
        val form = PapayooRoundEntryLogic.togglePayoo(PapayooRoundEntryForm(mode = PapayooEntryMode.DETAIL), ids[0], 7)
        assertEquals(form, PapayooRoundEntryLogic.togglePayoo(form, ids[1], 7))
        assertEquals(emptySet(), PapayooRoundEntryLogic.togglePayoo(form, ids[0], 7).payoos.getValue(ids[0]))
        assertEquals(form, PapayooRoundEntryLogic.togglePayoo(form, ids[0], 21))
    }

    @Test
    fun `corrected bets replace the bets of the round start`() {
        val form = PapayooRoundEntryForm(
            totals = totals(15, 52, 6, 169, 8),
            payooOneHolder = ids[4],
            bets = mapOf(ids[0] to "", ids[1] to "52"),
        )
        val evaluation = PapayooRoundEntryLogic.evaluate(form, ids, variants, null, mapOf(ids[0] to 15))
        assertEquals(mapOf(ids[1] to 52), evaluation.input?.bets)
    }

    @Test
    fun `a bet over 250 is reported`() {
        val form =
            PapayooRoundEntryForm(
                totals = totals(15, 52, 6, 169, 8),
                payooOneHolder = ids[4],
                bets = mapOf(ids[0] to "300"),
            )
        val evaluation = PapayooRoundEntryLogic.evaluate(form, ids, variants, null, emptyMap())
        assertEquals(listOf<PapayooRoundError>(PapayooRoundError.InvalidBet(ids[0])), evaluation.errors)
    }

    private val revenge = PapayooVariants(revenge = PapayooRevengeVariant())
    private val pending = listOf(PapayooRevenge(avenger = ids[3], culprit = ids[0]))

    @Test
    fun `the revenge is announced before the points and counts in the score`() {
        val form = PapayooRoundEntryForm(papayooGiver = ids[3], papayooHolder = ids[0])
        val started = PapayooRoundEntryLogic.evaluate(form, ids, revenge, null, emptyMap(), pending)
        assertEquals(PapayooRevengeTaken(pending.single(), points = 20), started.revenge)
        assertNull(started.score)
        val twice = PapayooRevenge(avenger = ids[3], culprit = ids[0], papayoos = 2)
        val both = PapayooRoundEntryLogic.evaluate(form, ids, revenge, null, emptyMap(), listOf(twice))
        assertEquals(PapayooRevengeTaken(twice, points = 40), both.revenge)
        val filled = form.copy(totals = totals(50, 50, 50, 50, 50))
        val score = assertNotNull(
            PapayooRoundEntryLogic.evaluate(filled, ids, revenge, null, emptyMap(), pending).score,
        )
        assertEquals(listOf(70, 50, 50, 50, 50), ids.map { score.totalOf(it) })
    }

    @Test
    fun `without the variant nobody has to say who played the papayoo`() {
        val form = PapayooRoundEntryForm(totals = totals(50, 50, 50, 50, 50), papayooGiver = ids[3])
        val evaluation = PapayooRoundEntryLogic.evaluate(form, ids, PapayooVariants.NONE, null, emptyMap())
        assertNull(evaluation.input?.papayooGiver)
        assertEquals(emptyList(), evaluation.errors)
        assertEquals(
            listOf(PapayooRoundError.PapayooHolderMissing),
            PapayooRoundEntryLogic.evaluate(form, ids, revenge, null, emptyMap()).errors,
        )
    }
}
