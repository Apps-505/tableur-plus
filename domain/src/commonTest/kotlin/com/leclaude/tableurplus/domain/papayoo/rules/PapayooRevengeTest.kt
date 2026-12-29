package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.FOUR_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.JULIE
import com.leclaude.tableurplus.domain.papayoo.fixtures.LEA
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.SAM
import com.leclaude.tableurplus.domain.papayoo.fixtures.round5
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Variante « Vengeance » (docs/REGLES.md, § 5). */
class PapayooRevengeTest {

    private val revenge = PapayooVariants(revenge = PapayooRevengeVariant())

    /** Manche où chacun prend 50 points : [giver] joue le Papayoo, [holder] le ramasse. */
    private fun given(giver: PlayerId, holder: PlayerId, input: PapayooRoundInput = round5(50, 50, 50, 50, 50)) =
        input.copy(papayooGiver = giver, papayooHolder = holder)

    private fun played(
        vararg rounds: PapayooRoundInput,
        variants: PapayooVariants = revenge,
        changes: List<PapayooSetupChange> = emptyList(),
        target: Int = 1000,
    ) = PapayooGameEngine.progress(
        PapayooGameSetup(FIVE_PLAYERS, variants),
        rounds.map { PapayooRoundRecord(it, target) },
        currentTarget = target,
        changes = changes,
    )

    private fun change(
        beforeRound: Int,
        variants: PapayooVariants = revenge,
        players: List<PlayerId> = FIVE_PLAYERS,
        arrivals: Map<PlayerId, Int> = emptyMap(),
    ) = PapayooSetupChange(beforeRound, PapayooGameSetup(players, variants), arrivals)

    private fun PapayooGameProgress.points(round: Int) =
        rounds[round - 1].score.players.filterValues { it.revengePoints != 0 }.mapValues { it.value.revengePoints }

    private val PapayooGameProgress.pending get() = nextRound.revenges

    @Test
    fun giving_the_papayoo_back_in_a_later_round_costs_twenty_points_more() {
        val progress = played(given(CAMILLE, SAM), given(PAUL, JULIE), given(SAM, CAMILLE))
        assertEquals(emptyMap(), progress.points(1))
        assertEquals(emptyMap(), progress.points(2))
        assertEquals(mapOf(CAMILLE to 20), progress.points(3))
        assertEquals(mapOf(CAMILLE to 170, PAUL to 150, JULIE to 150, SAM to 150, LEA to 150), progress.totals)
        // Les plis font toujours 250 : les points de vengeance s'y ajoutent.
        assertEquals(270, FIVE_PLAYERS.sumOf { progress.rounds.last().score.totalOf(it) })
        assertEquals(
            PapayooRevengeTaken(PapayooRevenge(avenger = SAM, culprit = CAMILLE), points = 20),
            progress.rounds.last().score.revenge,
        )
        assertEquals(listOf(PapayooRevenge(avenger = JULIE, culprit = PAUL)), progress.pending)
    }

    @Test
    fun giving_it_to_someone_else_is_no_revenge_and_keeps_it_possible() {
        val progress = played(given(CAMILLE, SAM), given(SAM, PAUL))
        assertEquals(emptyMap(), progress.points(2))
        assertEquals(listOf(PapayooRevenge(SAM, CAMILLE), PapayooRevenge(PAUL, SAM)), progress.pending)
    }

    @Test
    fun a_revenge_happens_once_and_cannot_be_avenged() {
        val progress = played(given(CAMILLE, SAM), given(SAM, CAMILLE), given(CAMILLE, SAM), given(SAM, CAMILLE))
        assertEquals(mapOf(CAMILLE to 20), progress.points(2))
        // Camille ne se venge pas de la vengeance de Sam : elle donne un nouveau Papayoo, que Sam peut lui rendre.
        assertEquals(emptyMap(), progress.points(3))
        assertEquals(mapOf(CAMILLE to 20), progress.points(4))
        assertEquals(emptyList(), progress.pending)
    }

    @Test
    fun a_papayoo_kept_by_whoever_played_it_changes_nothing() {
        val progress = played(given(CAMILLE, SAM), given(SAM, SAM), given(CAMILLE, CAMILLE))
        assertEquals(emptyMap(), progress.points(2))
        assertEquals(emptyMap(), progress.points(3))
        assertEquals(listOf(PapayooRevenge(SAM, CAMILLE)), progress.pending)
    }

    @Test
    fun several_papayoos_from_the_same_player_are_avenged_all_at_once() {
        val progress = played(given(CAMILLE, SAM), given(PAUL, SAM), given(CAMILLE, SAM), given(SAM, CAMILLE))
        assertEquals(mapOf(CAMILLE to 40), progress.points(4))
        // Paul doit encore le sien.
        assertEquals(listOf(PapayooRevenge(SAM, PAUL)), progress.pending)
        assertEquals(
            listOf(PapayooRevenge(SAM, CAMILLE, papayoos = 2), PapayooRevenge(SAM, PAUL)),
            progress.rounds.last().rules.revenges,
        )
    }

    @Test
    fun a_grand_slam_does_not_prevent_the_revenge() {
        val variants = revenge.copy(grandSlam = true)
        val slam = given(SAM, CAMILLE, round5(250, 0, 0, 0, 0))
        val progress = played(given(CAMILLE, SAM), slam, variants = variants)
        assertEquals(
            mapOf(CAMILLE to 20, PAUL to 250, JULIE to 250, SAM to 250, LEA to 250),
            FIVE_PLAYERS.associateWith { progress.rounds.last().score.totalOf(it) },
        )
    }

    @Test
    fun a_bet_is_judged_without_the_revenge_points() {
        val variants = revenge.copy(bet = PapayooBetVariant(PapayooBetPenalty.Fixed()), payooOneBonus = true)
        val first = given(CAMILLE, SAM).copy(payooOneHolder = PAUL)
        val second =
            given(SAM, CAMILLE, round5(60, 40, 50, 50, 50, payooOneHolder = CAMILLE, bets = mapOf(CAMILLE to 60)))
        val score = played(first, second, variants = variants).rounds.last().score.players.getValue(CAMILLE)
        assertIs<PapayooBetOutcome.Won>(score.bet)
        // 60 − 60 (pari réussi) − 10 (Payoo 1) + 20.
        assertEquals(10, score.total)
    }

    @Test
    fun the_exact_score_is_checked_with_the_revenge_points() {
        val variants = revenge.copy(exactScore = true)
        val rounds = arrayOf(given(CAMILLE, SAM), given(SAM, CAMILLE))
        val halved = played(*rounds, variants = variants, target = 120)
        assertEquals(setOf(CAMILLE), halved.rounds.last().halved)
        assertEquals(60, halved.totals.getValue(CAMILLE))
        assertFalse(halved.isTargetReached)
        assertTrue(played(*rounds, target = 120).isTargetReached)
    }

    @Test
    fun leaving_the_game_erases_the_revenges_even_after_a_return() {
        val four = PapayooRoundInput(FOUR_PLAYERS.zip(listOf(50, 50, 50, 100)).toMap())
        val left = change(3, players = FOUR_PLAYERS)
        val back = change(4, arrivals = mapOf(LEA to 100))
        listOf(LEA to SAM, SAM to LEA).forEach { (culprit, avenger) ->
            val rounds = arrayOf(given(culprit, avenger), given(CAMILLE, PAUL), given(JULIE, JULIE, four))
            val after = played(*rounds, changes = listOf(left, back))
            // Les vengeances des joueurs restés sont gardées.
            assertEquals(listOf(PapayooRevenge(PAUL, CAMILLE)), after.pending)
            val again = played(*rounds, given(avenger, culprit), changes = listOf(left, back))
            assertEquals(emptyMap(), again.points(4))
        }
    }

    @Test
    fun only_papayoos_given_with_the_variant_count() {
        val rounds = arrayOf(given(CAMILLE, SAM).copy(papayooGiver = null), given(SAM, CAMILLE))
        val turnedOn = played(*rounds, variants = PapayooVariants.NONE, changes = listOf(change(2)))
        assertEquals(emptyMap(), turnedOn.points(2))
        assertEquals(listOf(PapayooRevenge(CAMILLE, SAM)), turnedOn.pending)
    }

    @Test
    fun turning_the_variant_off_erases_the_pending_revenges() {
        val changes = listOf(change(2, PapayooVariants.NONE), change(3))
        val progress = played(given(CAMILLE, SAM), given(PAUL, JULIE), given(SAM, CAMILLE), changes = changes)
        assertEquals(emptyList(), progress.rounds[1].rules.revenges)
        assertEquals(emptyMap(), progress.points(3))
        assertEquals(listOf(PapayooRevenge(CAMILLE, SAM)), progress.pending)
    }

    @Test
    fun a_revenge_is_worth_the_points_of_the_round_where_it_is_taken() {
        val variants = PapayooVariants(revenge = PapayooRevengeVariant(35))
        val changes = listOf(change(2, variants))
        assertEquals(
            mapOf(CAMILLE to 35),
            played(given(CAMILLE, SAM), given(SAM, CAMILLE), changes = changes).points(2),
        )
    }

    @Test
    fun without_the_variant_nothing_changes() {
        val progress = played(given(CAMILLE, SAM), given(SAM, CAMILLE), variants = PapayooVariants.NONE)
        assertEquals(List(5) { 100 }, FIVE_PLAYERS.map { progress.totals.getValue(it) })
        assertNull(progress.rounds.last().score.revenge)
        assertEquals(emptyList(), progress.pending)
    }

    @Test
    fun correcting_or_deleting_the_last_round_recomputes_the_revenges() {
        val first = given(CAMILLE, SAM)
        assertEquals(mapOf(CAMILLE to 20), played(first, given(SAM, CAMILLE)).points(2))
        assertEquals(emptyMap(), played(first, given(PAUL, CAMILLE)).points(2))
        assertEquals(listOf(PapayooRevenge(SAM, CAMILLE)), played(first).pending)
    }

    @Test
    fun a_copied_game_keeps_its_pending_revenges() {
        val source = PapayooRoundRecord(given(CAMILLE, SAM), target = 350, inherited = true)
        val records = listOf(source, PapayooRoundRecord(given(SAM, CAMILLE), target = 500))
        val progress = PapayooGameEngine.progress(PapayooGameSetup(FIVE_PLAYERS, revenge), records, currentTarget = 500)
        assertEquals(120, progress.totals.getValue(CAMILLE))
    }

    @Test
    fun with_the_variant_both_players_are_required() {
        fun errors(giver: PlayerId?, holder: PlayerId?, variants: PapayooVariants = revenge) =
            PapayooRoundScorer.validate(
                round5(50, 50, 50, 50, 50).copy(papayooGiver = giver, papayooHolder = holder),
                FIVE_PLAYERS,
                variants,
            )
        assertEquals(
            listOf(PapayooRoundError.PapayooGiverMissing, PapayooRoundError.PapayooHolderMissing),
            errors(null, null),
        )
        assertEquals(listOf<PapayooRoundError>(PapayooRoundError.PapayooGiverMissing), errors(null, SAM))
        assertEquals(listOf<PapayooRoundError>(PapayooRoundError.PapayooHolderMissing), errors(SAM, null))
        assertEquals(emptyList(), errors(SAM, SAM))
        assertEquals(emptyList(), errors(null, null, PapayooVariants.NONE))
        assertEquals(
            listOf<PapayooRoundError>(PapayooRoundError.PlayersMismatch),
            errors(PlayerId(9), SAM),
        )
    }

    @Test
    fun the_points_stay_between_one_and_two_hundred_and_fifty() {
        assertEquals(20, PapayooRevengeVariant().points)
        listOf(0, 251).forEach { assertFailsWith<IllegalArgumentException> { PapayooRevengeVariant(it) } }
        listOf(1, 250).forEach { assertEquals(it, PapayooRevengeVariant(it).points) }
    }

    @Test
    fun a_round_without_the_giver_or_the_holder_opens_no_revenge() {
        val pending = listOf(PapayooRevenge(SAM, CAMILLE))
        listOf(null to null, CAMILLE to null, null to PAUL).forEach { (giver, holder) ->
            val round = round5(50, 50, 50, 50, 50).copy(papayooGiver = giver, papayooHolder = holder)
            assertNull(PapayooRevengeRules.opened(pending, round))
            assertEquals(pending, PapayooRevengeRules.after(pending, round))
        }
    }
}
