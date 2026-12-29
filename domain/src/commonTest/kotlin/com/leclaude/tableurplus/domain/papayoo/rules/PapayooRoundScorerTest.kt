package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.JULIE
import com.leclaude.tableurplus.domain.papayoo.fixtures.LEA
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.SAM
import com.leclaude.tableurplus.domain.papayoo.fixtures.round5
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.testing.assertRefused
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PapayooRoundScorerTest {

    private val fixedPenalty = PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.Fixed()))
    private val allVariants = PapayooVariants(
        grandSlam = true,
        payooOneBonus = true,
        bet = PapayooBetVariant(PapayooBetPenalty.Fixed()),
    )

    private fun totals(score: PapayooRoundScore): List<Int> = FIVE_PLAYERS.map { score.totalOf(it) }

    @Test
    fun base_rules_keep_trick_points() {
        val score = PapayooRoundScorer.score(round5(15, 52, 6, 169, 8), FIVE_PLAYERS, PapayooVariants.NONE)
        assertEquals(listOf(15, 52, 6, 169, 8), totals(score))
        assertNull(score.grandSlam)
    }

    @Test
    fun mockup_example_with_bets_and_payoo_one_bonus() {
        val input = round5(
            camille = 15,
            paul = 52,
            julie = 6,
            sam = 169,
            lea = 8,
            payooOneHolder = LEA,
            papayooHolder = SAM,
            bets = mapOf(CAMILLE to 15, JULIE to 0, LEA to 8),
        )
        val score = PapayooRoundScorer.score(input, FIVE_PLAYERS, allVariants)
        assertEquals(listOf(0, 52, 26, 169, -10), totals(score))
        assertEquals(PapayooBetOutcome.Won(15), score.players.getValue(CAMILLE).bet)
        assertEquals(PapayooBetOutcome.Lost(0, 20), score.players.getValue(JULIE).bet)
        assertNull(score.players.getValue(PAUL).bet)
    }

    @Test
    fun missed_bet_penalty_can_equal_the_announce() {
        val variants = PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.EqualToBet))
        val input = round5(30, 50, 60, 100, 10, bets = mapOf(PAUL to 35))
        val score = PapayooRoundScorer.score(input, FIVE_PLAYERS, variants)
        assertEquals(85, score.totalOf(PAUL))
    }

    @Test
    fun fixed_penalty_is_configurable() {
        val variants = PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.Fixed(points = 5)))
        val score =
            PapayooRoundScorer.score(round5(30, 50, 60, 100, 10, bets = mapOf(PAUL to 35)), FIVE_PLAYERS, variants)
        assertEquals(55, score.totalOf(PAUL))
        assertFailsWith<IllegalArgumentException> { PapayooBetPenalty.Fixed(points = -1) }
    }

    @Test
    fun fixed_penalty_can_be_zero() {
        val variants = PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.Fixed(points = 0)))
        val score =
            PapayooRoundScorer.score(round5(30, 50, 60, 100, 10, bets = mapOf(PAUL to 35)), FIVE_PLAYERS, variants)
        assertEquals(50, score.totalOf(PAUL))
    }

    @Test
    fun grand_slam_gives_0_to_its_author_and_250_to_the_others() {
        val input = round5(0, 0, 250, 0, 0, payooOneHolder = JULIE)
        val score = PapayooRoundScorer.score(input, FIVE_PLAYERS, allVariants)
        assertEquals(JULIE, score.grandSlam)
        assertEquals(listOf(250, 250, -10, 250, 250), totals(score))
    }

    @Test
    fun without_the_grand_slam_variant_250_points_stay_250_points() {
        val score = PapayooRoundScorer.score(round5(0, 0, 250, 0, 0), FIVE_PLAYERS, PapayooVariants.NONE)
        assertNull(score.grandSlam)
        assertEquals(250, score.totalOf(JULIE))
    }

    @Test
    fun bets_during_a_grand_slam_are_judged_on_the_points_actually_taken() {
        val variants = allVariants.copy(payooOneBonus = false)
        val input = round5(0, 0, 250, 0, 0, bets = mapOf(CAMILLE to 0, JULIE to 250))
        val score = PapayooRoundScorer.score(input, FIVE_PLAYERS, variants)
        assertEquals(250, score.totalOf(CAMILLE))
        assertEquals(-250, score.totalOf(JULIE))
    }

    @Test
    fun a_valid_round_has_no_errors() {
        assertTrue(
            PapayooRoundScorer.validate(round5(50, 50, 50, 50, 50), FIVE_PLAYERS, PapayooVariants.NONE).isEmpty(),
        )
    }

    @Test
    fun total_must_be_250() {
        val errors = PapayooRoundScorer.validate(round5(50, 50, 50, 50, 40), FIVE_PLAYERS, PapayooVariants.NONE)
        assertEquals(listOf<PapayooRoundError>(PapayooRoundError.WrongTotal(240)), errors)
    }

    @Test
    fun every_player_of_the_game_must_be_scored() {
        val input = PapayooRoundInput(trickPoints = mapOf(CAMILLE to 250))
        assertEquals(
            listOf<PapayooRoundError>(PapayooRoundError.PlayersMismatch),
            PapayooRoundScorer.validate(input, FIVE_PLAYERS, PapayooVariants.NONE),
        )
    }

    @Test
    fun negative_points_are_rejected() {
        val errors = PapayooRoundScorer.validate(round5(-10, 60, 50, 100, 50), FIVE_PLAYERS, PapayooVariants.NONE)
        assertEquals(listOf<PapayooRoundError>(PapayooRoundError.NegativePoints(CAMILLE)), errors)
    }

    @Test
    fun payoo_one_holder_is_required_with_the_bonus_and_must_have_points() {
        val variants = PapayooVariants(payooOneBonus = true)
        assertEquals(
            listOf<PapayooRoundError>(PapayooRoundError.PayooOneHolderMissing),
            PapayooRoundScorer.validate(round5(50, 50, 50, 50, 50), FIVE_PLAYERS, variants),
        )
        assertEquals(
            listOf<PapayooRoundError>(PapayooRoundError.HolderWithoutPoints(CAMILLE)),
            PapayooRoundScorer.validate(round5(0, 50, 50, 50, 100, payooOneHolder = CAMILLE), FIVE_PLAYERS, variants),
        )
    }

    @Test
    fun papayoo_holder_must_have_at_least_40_points() {
        val errors = PapayooRoundScorer.validate(
            round5(39, 50, 50, 50, 61, papayooHolder = CAMILLE),
            FIVE_PLAYERS,
            PapayooVariants.NONE,
        )
        assertEquals(listOf<PapayooRoundError>(PapayooRoundError.HolderWithoutPoints(CAMILLE)), errors)
    }

    @Test
    fun an_entry_with_both_cards_for_one_player_needs_41_points() {
        val variants = PapayooVariants(payooOneBonus = true)

        fun errors(points: Int, payooOneHolder: PlayerId = CAMILLE) = PapayooRoundScorer.validateEntry(
            round5(points, 50, 50, 50, 100 - points, papayooHolder = CAMILLE, payooOneHolder = payooOneHolder),
            FIVE_PLAYERS,
            variants,
        )
        assertEquals(listOf<PapayooRoundError>(PapayooRoundError.BothCardsWithoutPoints(CAMILLE)), errors(40))
        assertEquals(emptyList(), errors(41))
        assertEquals(emptyList(), errors(40, payooOneHolder = PAUL))
        // En dessous de 40, l'erreur de chaque carte suffit.
        assertEquals(listOf<PapayooRoundError>(PapayooRoundError.HolderWithoutPoints(CAMILLE)), errors(39))
    }

    /** Une partie ou une sauvegarde d'avant ce contrôle garde son score. */
    @Test
    fun a_round_already_saved_with_both_cards_and_40_points_keeps_its_score() {
        val input = round5(40, 50, 50, 50, 60, papayooHolder = CAMILLE, payooOneHolder = CAMILLE)
        val variants = PapayooVariants(payooOneBonus = true)
        assertEquals(emptyList(), PapayooRoundScorer.validate(input, FIVE_PLAYERS, variants))
        assertEquals(listOf(30, 50, 50, 50, 60), totals(PapayooRoundScorer.score(input, FIVE_PLAYERS, variants)))
    }

    @Test
    fun a_holder_may_have_taken_nothing_but_the_card() {
        // Le Papayoo seul fait 40 points, le Payoo 1 seul en fait 1.
        val input = round5(40, 1, 59, 50, 100, papayooHolder = CAMILLE, payooOneHolder = PAUL)
        val variants = PapayooVariants(payooOneBonus = true)
        assertEquals(emptyList(), PapayooRoundScorer.validate(input, FIVE_PLAYERS, variants))
        assertEquals(listOf(40, -9, 59, 50, 100), totals(PapayooRoundScorer.score(input, FIVE_PLAYERS, variants)))
    }

    @Test
    fun without_the_variant_the_payoo_one_holder_gets_no_bonus() {
        // La saisie détaillée connaît le détenteur du Payoo 1, que la variante soit active ou non.
        val input = round5(15, 52, 6, 169, 8, payooOneHolder = LEA)
        val score = PapayooRoundScorer.score(input, FIVE_PLAYERS, PapayooVariants.NONE)
        assertEquals(listOf(15, 52, 6, 169, 8), totals(score))
        assertEquals(0, score.players.getValue(LEA).payooOneBonus)
    }

    @Test
    fun bets_need_the_variant_known_players_and_a_value_between_0_and_250() {
        val input = round5(50, 50, 50, 50, 50, bets = mapOf(CAMILLE to 10))
        assertEquals(
            listOf<PapayooRoundError>(PapayooRoundError.BetsNotAllowed),
            PapayooRoundScorer.validate(input, FIVE_PLAYERS, PapayooVariants.NONE),
        )

        val stranger = round5(50, 50, 50, 50, 50, bets = mapOf(PlayerId(99) to 10))
        assertEquals(
            listOf<PapayooRoundError>(PapayooRoundError.PlayersMismatch),
            PapayooRoundScorer.validate(stranger, FIVE_PLAYERS, fixedPenalty),
        )

        val invalid = round5(50, 50, 50, 50, 50, bets = mapOf(SAM to 251, LEA to -1))
        assertEquals(
            setOf<PapayooRoundError>(PapayooRoundError.InvalidBet(SAM), PapayooRoundError.InvalidBet(LEA)),
            PapayooRoundScorer.validate(invalid, FIVE_PLAYERS, fixedPenalty).toSet(),
        )
    }

    @Test
    fun scoring_an_invalid_round_fails() {
        assertRefused("WrongTotal") {
            PapayooRoundScorer.score(round5(10, 10, 10, 10, 10), FIVE_PLAYERS, PapayooVariants.NONE)
        }
    }

    @Test
    fun a_card_holder_must_play_the_round() {
        val stranger = PlayerId(99)
        val errors = PapayooRoundScorer.validate(
            round5(50, 50, 50, 50, 50, papayooHolder = stranger, payooOneHolder = stranger),
            FIVE_PLAYERS,
            PapayooVariants.NONE,
        )
        assertEquals(List(2) { PapayooRoundError.HolderWithoutPoints(stranger) }, errors)
    }
}
