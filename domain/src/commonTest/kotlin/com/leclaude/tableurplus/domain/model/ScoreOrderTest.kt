package com.leclaude.tableurplus.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class ScoreOrderTest {
    private val scores = listOf(60, -5, 61, 20)

    @Test
    fun theBestScoreComesFirst() {
        assertEquals(listOf(-5, 20, 60, 61), scores.sortedWith(ScoreOrder.LOWEST_WINS.bestFirst()))
        assertEquals(listOf(61, 60, 20, -5), scores.sortedWith(ScoreOrder.HIGHEST_WINS.bestFirst()))
    }

    @Test
    fun theLeadIsPositiveForWhoeverIsAhead() {
        assertEquals(listOf(1, 0, -1), listOf(59, 60, 61).map { ScoreOrder.LOWEST_WINS.lead(it, 60) })
        assertEquals(listOf(-1, 0, 1), listOf(59, 60, 61).map { ScoreOrder.HIGHEST_WINS.lead(it, 60) })
    }
}
