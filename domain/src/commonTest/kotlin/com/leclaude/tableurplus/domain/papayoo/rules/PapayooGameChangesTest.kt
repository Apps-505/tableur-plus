package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.FOUR_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.round5
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** Changements de paramètres rejoués par le moteur : ce qui est lu, et ce qui est refusé. */
class PapayooGameChangesTest {

    private val setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE)
    private val records = List(2) { PapayooRoundRecord(round5(50, 50, 50, 50, 50), target = 350) }

    private fun progress(vararg changes: PapayooSetupChange) =
        PapayooGameEngine.progress(setup, records, currentTarget = 350, changes.toList())

    @Test
    fun a_change_is_found_by_its_round() {
        val change = PapayooSetupChange(beforeRound = 2, setup = setup.copy(firstDealer = PAUL))
        assertEquals(change, progress(change).changeBefore(2))
        assertNull(progress(change).changeBefore(1))
        assertNull(progress().changeBefore(2))
    }

    @Test
    fun changes_apply_in_the_order_of_the_rounds() {
        val four = PapayooSetupChange(beforeRound = 3, setup = PapayooGameSetup(FOUR_PLAYERS, PapayooVariants.NONE))
        val dealer = PapayooSetupChange(beforeRound = 2, setup = setup.copy(firstDealer = PAUL))
        val progress = progress(four, dealer)
        assertEquals(listOf(2, 3), progress.changes.map { it.beforeRound })
        assertEquals(FOUR_PLAYERS, progress.nextRound.players)
    }

    @Test
    fun two_changes_before_the_same_round_are_refused() {
        val change = PapayooSetupChange(beforeRound = 2, setup = setup)
        val error = assertFailsWith<IllegalArgumentException> { progress(change, change) }
        assertEquals("Deux changements avant la même manche", error.message)
    }

    @Test
    fun an_arrival_without_a_score_or_a_score_without_an_arrival_is_refused() {
        val six = PapayooSetupChange(beforeRound = 2, setup = setup.copy(players = FIVE_PLAYERS + PlayerId(6)))
        val nobody = PapayooSetupChange(beforeRound = 2, setup = setup, arrivals = mapOf(CAMILLE to 10))
        listOf(six, nobody).forEach { change ->
            val error = assertFailsWith<IllegalArgumentException> { progress(change) }
            assertEquals("Score d'arrivée manquant ou en trop : ${change.arrivals.keys}", error.message)
        }
    }

    @Test
    fun a_changed_target_needs_its_previous_value() {
        listOf(350 to null, null to 500).forEach { (previous, target) ->
            val error = assertFailsWith<IllegalArgumentException> {
                PapayooSetupChange(beforeRound = 2, setup, previousTarget = previous, target = target)
            }
            assertEquals("Cible avant et après attendues ensemble", error.message)
        }
    }

    @Test
    fun a_round_knows_its_passes() {
        val rotation = PapayooVariants(passRotation = PapayooPassRotation.LeftRight())
        val rules = progress().nextRound.copy(variants = rotation, passRound = 1)
        assertEquals(PapayooPass(CAMILLE, PAUL), rules.passes.first())
        assertEquals(PapayooPass(PAUL, CAMILLE), rules.copy(passRound = 2).passes[1])
    }
}
