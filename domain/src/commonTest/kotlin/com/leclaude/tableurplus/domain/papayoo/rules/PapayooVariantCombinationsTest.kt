package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.JULIE
import com.leclaude.tableurplus.domain.papayoo.fixtures.LEA
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.SAM
import com.leclaude.tableurplus.domain.papayoo.fixtures.round5
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Variantes actives ensemble : scores calculés à la main d'après docs/REGLES.md, § 5. */
class PapayooVariantCombinationsTest {

    private fun played(variants: PapayooVariants, target: Int, vararg rounds: PapayooRoundInput) =
        PapayooGameEngine.progress(
            PapayooGameSetup(FIVE_PLAYERS, variants),
            rounds.map { PapayooRoundRecord(it, target) },
            currentTarget = target,
        )

    @Test
    fun the_exact_score_is_checked_after_the_bet() {
        val variants = PapayooVariants(exactScore = true, bet = PapayooBetVariant(PapayooBetPenalty.Fixed(20)))
        // Paris ratés : Camille 100 + 20 = 120, pile ; Paul 120 + 20 = 140, il n'y est plus.
        val round = round5(100, 120, 10, 10, 10, bets = mapOf(CAMILLE to 40, PAUL to 10))
        val progress = played(variants, 120, round)
        assertEquals(mapOf(CAMILLE to 60, PAUL to 140, JULIE to 10, SAM to 10, LEA to 10), progress.totals)
        assertEquals(setOf(CAMILLE), progress.rounds.single().halved)
    }

    @Test
    fun the_exact_score_is_checked_after_the_payoo_one_bonus() {
        val variants = PapayooVariants(exactScore = true, payooOneBonus = true)

        fun camille(points: Int, other: Int) =
            played(variants, 100, round5(points, other, 20, 20, 20, payooOneHolder = CAMILLE)).totals[CAMILLE]
        // 110 − 10 = 100, pile : 50. 100 − 10 = 90 : pas de division.
        assertEquals(50, camille(points = 110, other = 80))
        assertEquals(90, camille(points = 100, other = 90))
    }

    @Test
    fun the_exact_score_applies_to_the_points_of_a_grand_slam() {
        val progress = played(PapayooVariants(grandSlam = true, exactScore = true), 250, round5(250, 0, 0, 0, 0))
        assertEquals(mapOf(CAMILLE to 0, PAUL to 125, JULIE to 125, SAM to 125, LEA to 125), progress.totals)
        assertFalse(progress.isTargetReached)
    }

    @Test
    fun a_papayoo_received_in_a_grand_slam_can_be_avenged() {
        val variants = PapayooVariants(grandSlam = true, revenge = PapayooRevengeVariant())
        val slam = round5(0, 0, 0, 250, 0).copy(papayooGiver = CAMILLE, papayooHolder = SAM)
        val back = round5(50, 50, 50, 50, 50).copy(papayooGiver = SAM, papayooHolder = CAMILLE)
        val progress = played(variants, 1000, slam, back)
        assertEquals(listOf(PapayooRevenge(avenger = SAM, culprit = CAMILLE)), progress.rounds[1].rules.revenges)
        assertEquals(mapOf(CAMILLE to 320, PAUL to 300, JULIE to 300, SAM to 50, LEA to 300), progress.totals)
    }

    @Test
    fun the_payoo_one_bonus_does_not_depend_on_the_pass() {
        listOf(PapayooPassRotation.LeftRight(), PapayooPassRotation.LeftRight(withNoPassRound = true)).forEach { pass ->
            val variants = PapayooVariants(payooOneBonus = true, passRotation = pass)
            val round = round5(50, 50, 50, 50, 50, payooOneHolder = CAMILLE)
            val totals = played(variants, 1000, round, round, round).rounds.map { it.totalsAfter[CAMILLE] }
            assertEquals(listOf<Int?>(40, 80, 120), totals)
        }
    }
}
