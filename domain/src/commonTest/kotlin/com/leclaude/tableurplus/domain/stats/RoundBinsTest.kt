package com.leclaude.tableurplus.domain.stats

import kotlin.test.Test
import kotlin.test.assertEquals

class RoundBinsTest {

    private val bins = RoundBins(listOf(0, 10))

    @Test
    fun rangesCoverEveryScoreWithoutOverlap() {
        assertEquals(listOf(null to 0, 1 to 10, 11 to null), bins.ranges)
        assertEquals(listOf(2, 2, 1), bins.count(listOf(-5, 0, 1, 10, 11)))
    }
}
