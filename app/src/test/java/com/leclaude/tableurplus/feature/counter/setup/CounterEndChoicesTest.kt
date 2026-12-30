package com.leclaude.tableurplus.feature.counter.setup

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CounterEndChoicesTest {

    @Test
    fun `a typed target goes from 1 to 99999`() {
        assertNull(CounterEndChoices.parseTarget("0"))
        assertEquals(1, CounterEndChoices.parseTarget("1"))
        assertEquals(99_999, CounterEndChoices.parseTarget(" 99999 "))
        assertNull(CounterEndChoices.parseTarget("100000"))
        assertNull(CounterEndChoices.parseTarget(""))
    }

    @Test
    fun `a typed number of rounds goes from 1 to 99`() {
        assertNull(CounterEndChoices.parseRounds("0"))
        assertEquals(1, CounterEndChoices.parseRounds("1"))
        assertEquals(99, CounterEndChoices.parseRounds("99"))
        assertNull(CounterEndChoices.parseRounds("100"))
        assertNull(CounterEndChoices.parseRounds("abc"))
    }
}
