package com.leclaude.tableurplus.feature.skyjo.round

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRules
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames.round
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.junit.Test
import kotlin.Int
import kotlin.String
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkyjoRoundEntryLogicTest {

    private val rules = SkyjoRoundRules(1, ids.take(3), SkyjoGameMode.SKYJOBAR.settings)
    private val totals = ids.take(3).associateWith { 60 }

    private fun evaluate(vararg scores: String, closer: Int? = 0) = SkyjoRoundEntryLogic.evaluate(
        SkyjoRoundEntryForm(ids.zip(scores.toList()).toMap(), closer?.let { ids[it] }),
        rules,
        totals,
    )

    @Test
    fun `only a leading minus and three digits are kept`() {
        assertEquals("-12", SkyjoRoundEntryLogic.clean(" -12"))
        assertEquals("-12", SkyjoRoundEntryLogic.clean("−1a2"))
        assertEquals("123", SkyjoRoundEntryLogic.clean("12-34"))
        assertEquals("", SkyjoRoundEntryLogic.clean("abc"))
        assertEquals("-", SkyjoRoundEntryLogic.clean("-"))
    }

    @Test
    fun `a score can be adjusted by one, down to a negative one, within the possible scores`() {
        assertEquals("6", SkyjoRoundEntryLogic.step("5", 1))
        assertEquals("-1", SkyjoRoundEntryLogic.step("0", -1))
        assertEquals("-1", SkyjoRoundEntryLogic.step("", -1))
        assertEquals("1", SkyjoRoundEntryLogic.step("-", 1))
        assertEquals("-17", SkyjoRoundEntryLogic.step("-17", -1))
        assertEquals("142", SkyjoRoundEntryLogic.step("142", 1))
    }

    @Test
    fun `an incomplete entry has no result`() {
        assertNull(evaluate("5", "", "12").input)
        assertNull(evaluate("5", "-", "12").input)
        assertNull(evaluate("5", "8", "12", closer = null).input)
    }

    @Test
    fun `an incomplete entry says what is missing`() {
        val nothing = SkyjoRoundEntryLogic.evaluate(SkyjoRoundEntryForm(), rules, totals)
        assertEquals(ids.take(3), nothing.missing)
        assertTrue(nothing.closerMissing)
        val evaluation = evaluate("5", "-", "150")
        assertEquals(listOf(ids[1]), evaluation.missing)
        assertEquals(setOf(ids[2]), evaluation.impossible)
        assertFalse(evaluation.closerMissing)
        val complete = evaluate("20", "15", "40")
        assertEquals(emptyList(), complete.missing)
        assertFalse(complete.closerMissing)
    }

    @Test
    fun `impossible scores are pointed out and block the round`() {
        val evaluation = evaluate("-18", "143", "142")
        assertEquals(setOf(ids[0], ids[1]), evaluation.impossible)
        assertNull(evaluation.input)
    }

    @Test
    fun `a complete entry shows what happens to each player`() {
        val evaluation = evaluate("20", "15", "40")
        assertEquals(mapOf(ids[0] to 20, ids[1] to 15, ids[2] to 40), evaluation.input?.scores)
        // Fermeture ratée : 40, soit 100 pile, puis Sauvetage.
        val closer = evaluation.previews.getValue(ids[0])
        assertEquals(40, closer.result.score)
        assertEquals(50, closer.result.totalAfter)
        assertEquals(listOf(true, false, true), ids.take(3).map { evaluation.previews.getValue(it).getsKit })
    }

    @Test
    fun `the draft keeps only readable scores`() {
        val form = SkyjoRoundEntryForm(mapOf(ids[0] to "-", ids[1] to "", ids[2] to "-4"), closer = ids[0])
        assertEquals(SkyjoRoundDraft(mapOf(ids[2] to -4), ids[0]), form.toDraft())
        assertEquals(SkyjoRoundEntryForm(mapOf(ids[2] to "-4"), ids[0]), SkyjoRoundEntryForm.from(form.toDraft()))
    }
}
