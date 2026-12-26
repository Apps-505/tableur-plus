package com.leclaude.tableurplus.ui.format

import org.junit.Test
import kotlin.test.assertEquals

class ScoresTest {

    @Test
    fun `decimals have one digit, the language separator and a real minus sign`() {
        assertEquals("18,4", decimal(18.44, ","))
        assertEquals("2.5", decimal(2.45001, "."))
        assertEquals("−0,5", decimal(-0.5, ","))
        assertEquals("0,0", decimal(-0.04, ","))
    }

    @Test
    fun `a share is rounded, and zero without anything to count`() {
        assertEquals(27, percent(3, 11))
        assertEquals(100, percent(4, 4))
        assertEquals(0, percent(0, 0))
    }
}
