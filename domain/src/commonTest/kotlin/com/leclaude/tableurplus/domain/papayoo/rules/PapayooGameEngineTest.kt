package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.JULIE
import com.leclaude.tableurplus.domain.papayoo.fixtures.LEA
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.SAM
import com.leclaude.tableurplus.domain.papayoo.fixtures.round5
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.testing.assertRefused
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PapayooGameEngineTest {

    private val baseSetup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE)
    private val exactSetup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants(exactScore = true))

    @Test
    fun totals_accumulate_round_after_round() {
        val records = listOf(
            PapayooRoundRecord(round5(20, 45, 60, 100, 25).copy(papayooSuit = PapayooSuit.HEARTS), target = 350),
            PapayooRoundRecord(round5(12, 30, 48, 40, 120), target = 350),
        )
        val progress = PapayooGameEngine.progress(baseSetup, records, currentTarget = 350)
        assertEquals(mapOf(CAMILLE to 32, PAUL to 75, JULIE to 108, SAM to 140, LEA to 145), progress.totals)
        assertEquals(
            mapOf(CAMILLE to 20, PAUL to 45, JULIE to 60, SAM to 100, LEA to 25),
            progress.rounds[0].totalsAfter,
        )
        assertEquals(listOf(1, 2), progress.rounds.map { it.number })
        assertEquals(3, progress.nextRoundNumber)
        assertEquals(318, progress.remainingBeforeTarget(CAMILLE))
        assertFalse(progress.isTargetReached)
    }

    @Test
    fun game_ends_when_a_player_reaches_the_target_and_the_lowest_score_wins() {
        val records = listOf(PapayooRoundRecord(round5(10, 20, 30, 150, 40), target = 150))
        val progress = PapayooGameEngine.progress(baseSetup, records, currentTarget = 150)
        assertTrue(progress.isTargetReached)
        assertEquals(setOf(CAMILLE), progress.winners)
    }

    @Test
    fun exact_score_halves_the_total_rounded_down_and_the_game_goes_on() {
        val records = listOf(PapayooRoundRecord(round5(101, 20, 30, 50, 49), target = 101))
        val progress = PapayooGameEngine.progress(exactSetup, records, currentTarget = 101)
        assertEquals(50, progress.totals.getValue(CAMILLE))
        assertEquals(setOf(CAMILLE), progress.rounds.single().halved)
        assertEquals(mapOf(CAMILLE to PapayooHalving(from = 101, to = 50)), progress.rounds.single().halvings)
        assertFalse(progress.isTargetReached)
    }

    @Test
    fun an_exact_score_does_not_save_a_game_ended_by_another_player() {
        val players = listOf(CAMILLE, PAUL, JULIE)
        val rounds = listOf(listOf(125, 120, 5), listOf(125, 120, 5), listOf(100, 132, 18))
            .map { PapayooRoundRecord(PapayooRoundInput(players.zip(it).toMap()), target = 350) }
        val setup = PapayooGameSetup(players, PapayooVariants(exactScore = true))
        val progress = PapayooGameEngine.progress(setup, rounds, currentTarget = 350)
        assertEquals(mapOf(CAMILLE to 175, PAUL to 372, JULIE to 28), progress.totals)
        assertTrue(progress.isTargetReached)
    }

    @Test
    fun without_the_exact_score_variant_hitting_the_target_ends_the_game() {
        val records = listOf(PapayooRoundRecord(round5(100, 20, 30, 50, 50), target = 100))
        val progress = PapayooGameEngine.progress(baseSetup, records, currentTarget = 100)
        assertEquals(100, progress.totals.getValue(CAMILLE))
        assertTrue(progress.isTargetReached)
    }

    @Test
    fun raising_the_target_to_resume_a_game_keeps_past_halvings() {
        val records = listOf(
            PapayooRoundRecord(round5(100, 20, 30, 50, 50), target = 100),
            PapayooRoundRecord(round5(50, 50, 50, 50, 50), target = 200),
        )
        val progress = PapayooGameEngine.progress(exactSetup, records, currentTarget = 200)
        assertEquals(100, progress.totals.getValue(CAMILLE))
        assertFalse(progress.isTargetReached)
    }

    @Test
    fun inherited_rounds_count_in_the_scores_of_a_duplicated_game() {
        val records = listOf(PapayooRoundRecord(round5(20, 45, 60, 100, 25), target = 350, inherited = true))
        val progress = PapayooGameEngine.progress(baseSetup, records, currentTarget = 350)
        assertEquals(20, progress.totals.getValue(CAMILLE))
    }

    @Test
    fun invalid_setups_and_targets_are_rejected() {
        assertRefused("Nombre de joueurs invalide") { PapayooGameSetup(listOf(CAMILLE, PAUL), PapayooVariants.NONE) }
        assertRefused("figure deux fois") {
            PapayooGameSetup(listOf(CAMILLE, PAUL, PAUL), PapayooVariants.NONE)
        }
        assertRefused("cible doit être positive") {
            PapayooGameEngine.progress(baseSetup, emptyList(), currentTarget = 0)
        }
    }
}
