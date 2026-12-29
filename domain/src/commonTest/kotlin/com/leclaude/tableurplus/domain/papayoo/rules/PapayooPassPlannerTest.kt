package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.JULIE
import com.leclaude.tableurplus.domain.papayoo.fixtures.LEA
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.SAM
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.testing.assertRefused
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PapayooPassPlannerTest {

    @Test
    fun without_rotation_everyone_always_passes_left() {
        (1..6).forEach { round -> assertEquals(1, PapayooPassPlanner.seatOffset(round, 5, null)) }
    }

    @Test
    fun left_right_alternates_and_never_skips() {
        val offsets = (1..4).map { PapayooPassPlanner.seatOffset(it, 5, PapayooPassRotation.LeftRight()) }
        assertEquals(listOf(1, 4, 1, 4), offsets)
    }

    @Test
    fun left_right_can_end_its_cycle_with_a_round_without_pass() {
        val offsets =
            (1..4).map { PapayooPassPlanner.seatOffset(it, 5, PapayooPassRotation.LeftRight(withNoPassRound = true)) }
        assertEquals(listOf(1, 4, null, 1), offsets)
    }

    @Test
    fun progressive_rotation_ends_its_cycle_with_a_round_without_pass() {
        val offsets = (1..6).map { PapayooPassPlanner.seatOffset(it, 5, PapayooPassRotation.Progressive) }
        assertEquals(listOf(1, 2, 3, 4, null, 1), offsets)
    }

    @Test
    fun progressive_rotation_with_3_players() {
        val offsets = (1..4).map { PapayooPassPlanner.seatOffset(it, 3, PapayooPassRotation.Progressive) }
        assertEquals(listOf(1, 2, null, 1), offsets)
    }

    @Test
    fun passes_go_to_the_player_two_seats_to_the_left_in_round_2_of_progressive_rotation() {
        val passes = PapayooPassPlanner.passes(2, FIVE_PLAYERS, PapayooPassRotation.Progressive)
        assertEquals(
            listOf(
                PapayooPass(CAMILLE, JULIE),
                PapayooPass(PAUL, SAM),
                PapayooPass(JULIE, LEA),
                PapayooPass(SAM, CAMILLE),
                PapayooPass(LEA, PAUL),
            ),
            passes,
        )
    }

    @Test
    fun right_pass_goes_to_the_previous_player() {
        val passes = PapayooPassPlanner.passes(2, FIVE_PLAYERS, PapayooPassRotation.LeftRight())
        assertEquals(PapayooPass(CAMILLE, LEA), passes.first())
    }

    @Test
    fun no_passes_on_a_round_without_pass() {
        assertTrue(PapayooPassPlanner.passes(5, FIVE_PLAYERS, PapayooPassRotation.Progressive).isEmpty())
        assertNull(PapayooPassPlanner.seatOffset(5, 5, PapayooPassRotation.Progressive))
    }

    @Test
    fun invalid_inputs_are_rejected() {
        assertRefused("numérotées à partir de 1") { PapayooPassPlanner.seatOffset(0, 5, null) }
        assertRefused("Nombre de joueurs invalide") { PapayooPassPlanner.seatOffset(1, 2, null) }
        assertRefused("assis deux fois") { PapayooPassPlanner.passes(1, listOf(CAMILLE, CAMILLE, PAUL), null) }
    }
}
