package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.JULIE
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.SAM
import kotlin.test.Test
import kotlin.test.assertEquals

class PapayooRankingTest {

    @Test
    fun ties_share_a_place_and_the_next_place_is_skipped() {
        val totals = mapOf(CAMILLE to 120, PAUL to 80, JULIE to 80, SAM to 200)
        val ranking = PapayooRanking.of(totals)
        assertEquals(listOf(1, 1, 3, 4), ranking.map { it.place })
        assertEquals(setOf(PAUL, JULIE), PapayooRanking.winners(totals))
    }

    @Test
    fun ranking_is_sorted_from_lowest_to_highest() {
        val ranking = PapayooRanking.of(mapOf(CAMILLE to 30, PAUL to 10, JULIE to 20))
        assertEquals(listOf(PAUL, JULIE, CAMILLE), ranking.map { it.player })
    }
}
