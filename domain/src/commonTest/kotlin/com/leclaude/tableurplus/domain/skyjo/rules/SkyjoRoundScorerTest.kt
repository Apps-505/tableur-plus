package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoAdjustment
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoClosing
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoPlayerRound
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val ALICE = PlayerId(1)
private val BOB = PlayerId(2)
private val CLEO = PlayerId(3)

class SkyjoRoundScorerTest {

    private val survival = SkyjoGameMode.SURVIVAL.settings

    /** Résultat d'Alice, partie de [before], face à Bob qui fait [other]. */
    private fun alice(
        before: Int,
        cards: Int,
        other: Int,
        closes: Boolean,
        settings: SkyjoGameSettings = survival,
    ): SkyjoPlayerRound {
        val input = SkyjoRoundInput(mapOf(ALICE to cards, BOB to other), closer = if (closes) ALICE else BOB)
        return SkyjoRoundScorer(settings).score(mapOf(ALICE to before, BOB to 0), input).getValue(ALICE)
    }

    // Exemples de référence : docs/REGLES.md, « Skyjo ».

    @Test
    fun failedClosingReachingTheLimitIsRescued() {
        val result = alice(before = 60, cards = 20, other = 5, closes = true)
        assertEquals(SkyjoClosing.FAILURE, result.closing)
        assertEquals(40, result.score)
        assertEquals(SkyjoAdjustment.RESCUE, result.adjustment)
        assertEquals(50, result.totalAfter)
    }

    @Test
    fun successfulClosingGetsTheBonus() {
        val result = alice(before = 30, cards = 5, other = 6, closes = true)
        assertEquals(SkyjoClosing.SUCCESS, result.closing)
        assertEquals(0, result.score)
        assertEquals(30, result.totalAfter)
    }

    @Test
    fun tiedClosingIsDoubled() {
        val result = alice(before = 40, cards = 8, other = 8, closes = true)
        assertEquals(16, result.score)
        assertEquals(56, result.totalAfter)
    }

    @Test
    fun negativeScoreIsNeverDoubled() {
        val result = alice(before = 40, cards = -2, other = -3, closes = true)
        assertEquals(SkyjoClosing.FAILURE, result.closing)
        assertEquals(-2, result.score)
        assertEquals(38, result.totalAfter)
    }

    @Test
    fun milestoneGivesTheBonus() {
        val result = alice(before = 63, cards = 12, other = 0, closes = false)
        assertEquals(SkyjoAdjustment.MILESTONE, result.adjustment)
        assertEquals(65, result.totalAfter)
    }

    @Test
    fun aboveTheLimitIsEliminated() {
        val result = alice(before = 90, cards = 11, other = 0, closes = false)
        assertEquals(101, result.totalAfter)
        assertTrue(result.eliminated)
    }

    // Cas limites.

    @Test
    fun zeroStaysZeroOnFailedClosing() {
        assertEquals(0, alice(before = 10, cards = 0, other = -1, closes = true).score)
    }

    @Test
    fun withoutVariantsOnlyTheDoublingApplies() {
        val classic = SkyjoGameMode.CLASSIC.settings
        assertEquals(5, alice(before = 0, cards = 5, other = 6, closes = true, settings = classic).score)
        assertEquals(14, alice(before = 0, cards = 7, other = 6, closes = true, settings = classic).score)
        assertEquals(75, alice(before = 63, cards = 12, other = 0, closes = false, settings = classic).totalAfter)
        assertEquals(100, alice(before = 90, cards = 10, other = 0, closes = false, settings = classic).totalAfter)
        assertFalse(alice(before = 90, cards = 20, other = 0, closes = false, settings = classic).eliminated)
    }

    @Test
    fun correctionsAreNotChained() {
        // 50 obtenu par Sauvetage : pas de palier. 75 − 25 = 50 : pas de second palier.
        assertEquals(50, alice(before = 80, cards = 20, other = 0, closes = false).totalAfter)
        val settings = SkyjoGameSettings(variants = SkyjoVariants(milestoneBonus = -25))
        assertEquals(50, alice(before = 70, cards = 5, other = 0, closes = false, settings = settings).totalAfter)
    }

    @Test
    fun unchangedTotalDoesNotTriggerAMilestone() {
        val result = alice(before = 50, cards = 0, other = 3, closes = false)
        assertEquals(SkyjoAdjustment.NONE, result.adjustment)
        assertEquals(50, result.totalAfter)
    }

    @Test
    fun milestonesCanBeReachedFromAbove() {
        assertEquals(15, alice(before = 27, cards = -2, other = 3, closes = false).totalAfter)
    }

    @Test
    fun zeroAndNegativeTotalsAreNotMilestones() {
        assertEquals(0, alice(before = 2, cards = -2, other = 3, closes = false).totalAfter)
        assertEquals(-25, alice(before = -20, cards = -5, other = 3, closes = false).totalAfter)
    }

    @Test
    fun rulesFollowTheLimit() {
        val settings = SkyjoGameSettings(SkyjoGameEnd.PointLimit(150), survival.variants)
        assertEquals(75, alice(before = 140, cards = 10, other = 0, closes = false, settings = settings).totalAfter)
        assertEquals(90, alice(before = 90, cards = 10, other = 0, closes = false, settings = settings).totalAfter)
        assertEquals(115, alice(before = 115, cards = 10, other = 0, closes = false, settings = settings).totalAfter)
        assertFalse(alice(before = 140, cards = 9, other = 0, closes = false, settings = settings).eliminated)
        assertTrue(alice(before = 140, cards = 11, other = 0, closes = false, settings = settings).eliminated)
    }

    @Test
    fun roundCountKeepsOnlyMilestones() {
        val settings = SkyjoGameSettings(SkyjoGameEnd.RoundCount(10), survival.variants)
        assertEquals(90, alice(before = 90, cards = 10, other = 0, closes = false, settings = settings).totalAfter)
        assertEquals(140, alice(before = 140, cards = 10, other = 0, closes = false, settings = settings).totalAfter)
        assertFalse(alice(before = 140, cards = 20, other = 0, closes = false, settings = settings).eliminated)
    }

    @Test
    fun exactLimitWithoutRescueIsNotEliminated() {
        val settings = SkyjoGameSettings(variants = SkyjoVariants(survival = true, milestoneBonus = -10))
        val result = alice(before = 90, cards = 10, other = 0, closes = false, settings = settings)
        assertEquals(100, result.totalAfter)
        assertFalse(result.eliminated)
    }

    private fun kits(totals: Map<PlayerId, Int>, scores: Map<PlayerId, Int>, closer: PlayerId): Set<PlayerId> {
        val scorer = SkyjoRoundScorer(survival)
        return scorer.kitHolders(scorer.score(totals, SkyjoRoundInput(scores, closer)))
    }

    private val start = mapOf(ALICE to 0, BOB to 0, CLEO to 0)

    @Test
    fun kitGoesToTheWorstScoreAfterDoubling() {
        assertEquals(setOf(ALICE), kits(start, mapOf(ALICE to 11, BOB to 20, CLEO to 3), closer = ALICE))
    }

    @Test
    fun tiedWorstScoresEachGetAKit() {
        assertEquals(setOf(ALICE, BOB), kits(start, mapOf(ALICE to 10, BOB to 20, CLEO to 3), closer = ALICE))
    }

    @Test
    fun kitSkipsEliminatedPlayers() {
        val totals = mapOf(ALICE to 90, BOB to 0, CLEO to 0)
        assertEquals(setOf(BOB), kits(totals, mapOf(ALICE to 30, BOB to 20, CLEO to 3), closer = CLEO))
    }

    @Test
    fun noKitWithoutTheVariant() {
        val scorer = SkyjoRoundScorer(SkyjoGameMode.CLASSIC.settings)
        val round = scorer.score(start, SkyjoRoundInput(mapOf(ALICE to 1, BOB to 2, CLEO to 3), ALICE))
        assertEquals(emptySet(), scorer.kitHolders(round))
    }
}
