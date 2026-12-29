package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.JULIE
import com.leclaude.tableurplus.domain.papayoo.fixtures.LEA
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.SAM
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PapayooCardTallyTest {

    private val complete = PapayooCardTally(
        payoos = mapOf(
            CAMILLE to setOf(15),
            PAUL to setOf(4, 6, 8, 10, 13, 17),
            JULIE to setOf(),
            SAM to setOf(2, 3, 5, 9, 11, 12, 14, 16, 18, 19, 20),
            LEA to setOf(1, 7),
        ),
        papayooHolder = SAM,
    )

    @Test
    fun trick_points_add_payoos_and_the_papayoo() {
        val points = complete.trickPoints(FIVE_PLAYERS)
        assertEquals(mapOf(CAMILLE to 15, PAUL to 58, JULIE to 0, SAM to 169, LEA to 8), points)
        assertEquals(PapayooDeck.ROUND_TOTAL, points.values.sum())
    }

    @Test
    fun a_complete_tally_has_every_payoo_once_and_the_papayoo() {
        assertTrue(complete.isComplete)
        assertEquals(LEA, complete.payooOneHolder)
    }

    @Test
    fun missing_and_duplicated_payoos_are_reported() {
        val tally = PapayooCardTally(payoos = mapOf(CAMILLE to setOf(1, 2), PAUL to setOf(2)), papayooHolder = null)
        assertEquals(setOf(2), tally.duplicatedPayoos)
        assertEquals((3..20).toSet(), tally.unassignedPayoos)
        assertFalse(tally.isComplete)
    }

    @Test
    fun tally_is_incomplete_until_the_papayoo_holder_is_chosen() {
        assertFalse(complete.copy(papayooHolder = null).isComplete)
        assertNull(PapayooCardTally(payoos = emptyMap(), papayooHolder = null).payooOneHolder)
    }

    @Test
    fun payoo_values_are_checked() {
        assertFailsWith<IllegalArgumentException> {
            PapayooCardTally(payoos = mapOf(CAMILLE to setOf(21)), papayooHolder = null)
        }
    }

    @Test
    fun payoos_go_from_1_to_20() {
        assertFailsWith<IllegalArgumentException> {
            PapayooCardTally(payoos = mapOf(CAMILLE to setOf(0)), papayooHolder = null)
        }
        assertEquals(21, PapayooCardTally(mapOf(CAMILLE to setOf(1, 20)), null).trickPoints(FIVE_PLAYERS)[CAMILLE])
    }

    @Test
    fun a_tally_with_a_missing_payoo_is_incomplete() {
        val missing = complete.copy(payoos = complete.payoos + (LEA to setOf(1)))
        assertEquals(setOf(7), missing.unassignedPayoos)
        assertFalse(missing.isComplete)
    }

    @Test
    fun a_player_without_any_checked_payoo_has_no_points_or_the_papayoo_alone() {
        val tally = PapayooCardTally(payoos = mapOf(CAMILLE to setOf(5)), papayooHolder = PAUL)
        assertEquals(mapOf(CAMILLE to 5, PAUL to 40, JULIE to 0), tally.trickPoints(listOf(CAMILLE, PAUL, JULIE)))
    }
}
