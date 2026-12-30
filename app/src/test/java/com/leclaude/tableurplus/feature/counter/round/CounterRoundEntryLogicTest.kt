package com.leclaude.tableurplus.feature.counter.round

import com.leclaude.tableurplus.testing.SampleGames.ids
import org.junit.Test
import kotlin.test.assertEquals

class CounterRoundEntryLogicTest {

    @Test
    fun `only a leading minus and four digits are kept`() {
        assertEquals("-9999", CounterRoundEntryLogic.clean(" -9999"))
        assertEquals("-12", CounterRoundEntryLogic.clean("−1a2"))
        assertEquals("1234", CounterRoundEntryLogic.clean("12-345"))
        assertEquals("-", CounterRoundEntryLogic.clean("-"))
        assertEquals("", CounterRoundEntryLogic.clean("abc"))
    }

    @Test
    fun `a digit typed before the lone minus sign keeps it, erasing it does not`() {
        assertEquals("-2", CounterRoundEntryLogic.clean("2-", before = "-"))
        assertEquals("", CounterRoundEntryLogic.clean("", before = "-"))
        assertEquals("2", CounterRoundEntryLogic.clean("2", before = "-"))
        assertEquals("12", CounterRoundEntryLogic.clean("12-", before = "12"))
    }

    @Test
    fun `minus writes its sign in an empty field, then changes the score by one`() {
        assertEquals("-", CounterRoundEntryLogic.step("", -1))
        assertEquals("-", CounterRoundEntryLogic.step("-", -1))
        assertEquals("4", CounterRoundEntryLogic.step("5", -1))
        assertEquals("-1", CounterRoundEntryLogic.step("0", -1))
        assertEquals("-9999", CounterRoundEntryLogic.step("-9998", -1))
        assertEquals("-9999", CounterRoundEntryLogic.step("-9999", -1))
    }

    @Test
    fun `plus changes the score by one, an empty field counting as zero`() {
        assertEquals("1", CounterRoundEntryLogic.step("", 1))
        assertEquals("1", CounterRoundEntryLogic.step("-", 1))
        assertEquals("0", CounterRoundEntryLogic.step("-1", 1))
        assertEquals("9999", CounterRoundEntryLogic.step("9998", 1))
        assertEquals("9999", CounterRoundEntryLogic.step("9999", 1))
    }

    @Test
    fun `an empty field or a lone minus has no score, zero has one`() {
        val texts = mapOf(ids[0] to "", ids[1] to "-", ids[2] to "0", ids[3] to "-26")
        val scores = mapOf(ids[2] to 0, ids[3] to -26)
        assertEquals(scores, CounterRoundEntryLogic.read(texts))
        assertEquals(mapOf(ids[2] to "0", ids[3] to "-26"), CounterRoundEntryLogic.texts(scores))
    }
}
