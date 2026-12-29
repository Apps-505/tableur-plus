package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.JULIE
import com.leclaude.tableurplus.domain.papayoo.fixtures.LEA
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.SAM
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.testing.assertRefused
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PapayooDealerTest {

    @Test
    fun by_default_the_first_seated_player_deals_and_it_turns_clockwise() {
        val setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE)
        assertEquals(listOf(CAMILLE, PAUL, JULIE, SAM, LEA, CAMILLE), (1..6).map(setup::dealer))
    }

    @Test
    fun the_chosen_first_dealer_can_turn_counterclockwise() {
        val setup =
            PapayooGameSetup(
                FIVE_PLAYERS,
                PapayooVariants.NONE,
                firstDealer = JULIE,
                dealerRotation = PapayooDealerRotation.COUNTERCLOCKWISE,
            )
        assertEquals(listOf(JULIE, PAUL, CAMILLE, LEA, SAM, JULIE), (1..6).map(setup::dealer))
    }

    @Test
    fun the_first_dealer_must_play_and_rounds_start_at_1() {
        assertRefused("premier donneur") {
            PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE, firstDealer = PlayerId(99))
        }
        assertRefused("numérotées à partir de 1") { PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE).dealer(0) }
    }

    @Test
    fun a_draft_is_empty_until_something_is_entered() {
        assertTrue(PapayooRoundDraft.EMPTY.isEmpty)
        assertFalse(PapayooRoundDraft(papayooSuit = PapayooSuit.CLUBS).isEmpty)
        assertFalse(PapayooRoundDraft(bets = mapOf(SAM to 10)).isEmpty)
    }
}
