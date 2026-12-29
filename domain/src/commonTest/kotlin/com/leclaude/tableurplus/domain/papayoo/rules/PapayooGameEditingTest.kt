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
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.testing.assertRefused
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PapayooGameEditingTest {

    private val bets = PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.Fixed()))
    private val setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE, firstDealer = CAMILLE)

    /** Deux manches à 5 joueurs : Camille 30, Paul 60, Julie 90, Sam 120, Léa 200. */
    private val game = PapayooSavedGame(
        id = 1,
        createdAt = 0,
        setup = setup,
        records = listOf(
            PapayooRoundRecord(round5(10, 30, 40, 60, 110), target = 350),
            PapayooRoundRecord(round5(20, 30, 50, 60, 90), target = 350),
        ),
        target = 350,
        finish = null,
    )

    private fun edit(
        players: List<PlayerId> = FIVE_PLAYERS,
        variants: PapayooVariants = PapayooVariants.NONE,
        dealer: PlayerId = JULIE,
        rotation: PapayooDealerRotation = PapayooDealerRotation.CLOCKWISE,
        target: Int = 350,
        arrivals: Map<PlayerId, Int> = emptyMap(),
    ) = PapayooGameEdit(players, variants, dealer, rotation, target, arrivals)

    /** Ce que fait le dépôt : remplace le changement prévu pour la prochaine manche et enregistre la cible. */
    private fun PapayooSavedGame.edited(edit: PapayooGameEdit) = copy(
        changes =
            changes.filter { it.beforeRound != records.size + 1 } +
                listOfNotNull(PapayooGameEditing.change(edit, this)),
        target = edit.target,
    )

    private fun round4(vararg points: Int, players: List<PlayerId> = FOUR_PLAYERS) =
        PapayooRoundInput(trickPoints = players.zip(points.toList()).toMap())

    @Test
    fun nothing_changed_records_no_change() {
        assertNull(PapayooGameEditing.change(edit(), game))
    }

    @Test
    fun changing_only_the_dealer_is_a_change() {
        val change = PapayooGameEditing.change(edit(dealer = SAM), game)
        assertEquals(PapayooSetupChange(beforeRound = 3, setup = setup.copy(firstDealer = SAM)), change)
    }

    @Test
    fun changing_only_the_dealing_direction_is_a_change() {
        val rotation = PapayooDealerRotation.COUNTERCLOCKWISE
        val change = PapayooGameEditing.change(edit(rotation = rotation), game)
        val expected = setup.copy(firstDealer = JULIE, dealerRotation = rotation)
        assertEquals(PapayooSetupChange(beforeRound = 3, setup = expected), change)
    }

    @Test
    fun a_target_left_as_it_was_is_not_recorded_as_changed() {
        val change = assertNotNull(PapayooGameEditing.change(edit(variants = bets), game))
        assertNull(change.previousTarget)
        assertNull(change.target)
    }

    @Test
    fun new_variants_apply_from_the_next_round_and_past_rounds_keep_their_rules() {
        val edited = game.edited(edit(variants = bets))
        val next = PapayooRoundRecord(round5(10, 20, 30, 40, 150, bets = mapOf(CAMILLE to 10)), target = 350)
        val progress = edited.copy(records = edited.records + next).progress
        assertEquals(PapayooVariants.NONE, progress.rounds[1].rules.variants)
        assertEquals(bets, progress.rounds[2].rules.variants)
        // Pari réussi : la manche de Camille vaut 10 − 10 = 0.
        assertEquals(30, progress.totals.getValue(CAMILLE))
        // Correction d'une ancienne manche : ses règles (sans paris) refusent toujours un pari.
        assertEquals(
            listOf(PapayooRoundError.BetsNotAllowed),
            PapayooRoundScorer.validate(next.input, FIVE_PLAYERS, PapayooVariants.NONE),
        )
    }

    @Test
    fun an_arriving_player_starts_with_the_given_score_proposed_as_the_rounded_average() {
        assertEquals(100, PapayooGameEditing.defaultArrivalScore(game.progress))
        val players = FIVE_PLAYERS + PlayerId(6)
        val edited = game.edited(edit(players = players, arrivals = mapOf(PlayerId(6) to 100)))
        assertEquals(100, edited.progress.totals.getValue(PlayerId(6)))
        assertEquals(players, edited.progress.nextRound.players)
        assertEquals(players, edited.progress.allPlayers)
        // Score d'arrivée obligatoire pour un nouveau joueur, interdit pour un joueur déjà présent.
        assertEquals(listOf(PapayooEditError.Arrivals), PapayooGameEditing.validate(edit(players = players), game))
        assertEquals(
            listOf(PapayooEditError.Arrivals),
            PapayooGameEditing.validate(edit(arrivals = mapOf(CAMILLE to 0)), game),
        )
    }

    @Test
    fun an_arrival_score_can_be_zero_but_not_negative() {
        fun arrival(score: Int) = edit(players = FIVE_PLAYERS + PlayerId(6), arrivals = mapOf(PlayerId(6) to score))
        assertEquals(emptyList(), PapayooGameEditing.validate(arrival(0), game))
        assertEquals(listOf(PapayooEditError.Arrivals), PapayooGameEditing.validate(arrival(-1), game))
    }

    @Test
    fun a_player_cannot_sit_twice() {
        val twice = edit(players = FOUR_PLAYERS + CAMILLE)
        assertEquals(listOf(PapayooEditError.PlayerCount), PapayooGameEditing.validate(twice, game))
    }

    @Test
    fun a_player_who_leaves_keeps_his_rounds_but_leaves_the_ranking() {
        val edited = game.edited(edit(players = FOUR_PLAYERS))
        val progress = edited.copy(records = edited.records + PapayooRoundRecord(round4(50, 50, 50, 100), 350)).progress
        assertEquals(FOUR_PLAYERS.toSet(), progress.totals.keys)
        assertEquals(mapOf(LEA to 200), progress.departed)
        assertEquals(FIVE_PLAYERS, progress.allPlayers)
        assertEquals(4, progress.ranking.size)
        assertEquals(FOUR_PLAYERS, progress.rounds[2].rules.players)
    }

    @Test
    fun a_player_who_comes_back_gets_a_new_arrival_score() {
        val left = game.edited(edit(players = FOUR_PLAYERS))
        val played = left.copy(records = left.records + PapayooRoundRecord(round4(50, 50, 50, 100), 350))
        assertEquals(listOf(PapayooEditError.Arrivals), PapayooGameEditing.validate(edit(dealer = SAM), played))
        val back = played.edited(edit(dealer = SAM, arrivals = mapOf(LEA to 120)))
        assertEquals(120, back.progress.totals.getValue(LEA))
        assertTrue(back.progress.departed.isEmpty())
    }

    @Test
    fun the_chosen_dealer_deals_the_next_round_then_rotation_goes_on() {
        assertEquals(JULIE, game.progress.nextRound.dealer)
        val edited = game.edited(edit(dealer = LEA, rotation = PapayooDealerRotation.COUNTERCLOCKWISE))
        assertEquals(LEA, edited.progress.nextRound.dealer)
        val after = edited.copy(records = edited.records + PapayooRoundRecord(round5(50, 50, 50, 50, 50), 350)).progress
        assertEquals(SAM, after.nextRound.dealer)
        // Les donneurs des manches jouées ne changent pas.
        assertEquals(listOf(CAMILLE, PAUL, LEA), after.rounds.map { it.rules.dealer })
    }

    @Test
    fun changing_only_the_target_keeps_dealers_and_the_pass_cycle() {
        val progressive =
            game.copy(setup = setup.copy(variants = PapayooVariants(passRotation = PapayooPassRotation.Progressive)))
        val edited = progressive.edited(
            edit(variants = PapayooVariants(passRotation = PapayooPassRotation.Progressive), target = 500),
        )
        assertEquals(progressive.progress.nextRound, edited.progress.nextRound)
        assertEquals(500, edited.target)
        val change = edited.changes.single()
        assertEquals(350, change.previousTarget)
        assertEquals(500, change.target)
    }

    @Test
    fun the_pass_cycle_restarts_when_the_rotation_or_the_number_of_players_changes() {
        assertEquals(3, game.progress.nextRound.passRound)
        val rotation = game.edited(edit(variants = PapayooVariants(passRotation = PapayooPassRotation.Progressive)))
        assertEquals(1, rotation.progress.nextRound.passRound)
        val players = game.edited(edit(players = FOUR_PLAYERS))
        assertEquals(1, players.progress.nextRound.passRound)
    }

    @Test
    fun the_target_must_stay_above_the_highest_score_of_the_players_present() {
        assertEquals(listOf(PapayooEditError.TargetTooLow(201)), PapayooGameEditing.validate(edit(target = 200), game))
        // Léa partie : son score ne compte plus.
        assertEquals(emptyList(), PapayooGameEditing.validate(edit(players = FOUR_PLAYERS, target = 121), game))
        val arrival = edit(players = FIVE_PLAYERS + PlayerId(6), arrivals = mapOf(PlayerId(6) to 300), target = 300)
        assertEquals(listOf(PapayooEditError.TargetTooLow(301)), PapayooGameEditing.validate(arrival, game))
    }

    @Test
    fun player_count_dealer_and_finished_games_are_checked() {
        assertTrue(
            PapayooEditError.PlayerCount in PapayooGameEditing.validate(edit(players = listOf(CAMILLE, PAUL)), game),
        )
        assertTrue(
            PapayooEditError.DealerAbsent in
                PapayooGameEditing.validate(edit(players = FOUR_PLAYERS, dealer = LEA), game),
        )
        val finished = game.copy(finish = PapayooFinishState(1, manual = true))
        assertEquals(listOf(PapayooEditError.Finished), PapayooGameEditing.validate(edit(target = 400), finished))
        assertRefused("TargetTooLow") { PapayooGameEditing.change(edit(target = 10), game) }
    }

    @Test
    fun a_second_edit_before_the_same_round_replaces_the_first_one() {
        val first = game.edited(edit(players = FIVE_PLAYERS + PlayerId(6), arrivals = mapOf(PlayerId(6) to 100)))
        assertEquals(game, PapayooGameEditing.base(first).copy(changes = emptyList()))
        val second = first.edited(edit(variants = bets))
        assertEquals(FIVE_PLAYERS, second.progress.setup.players)
        assertEquals(bets, second.progress.setup.variants)
        assertEquals(1, second.changes.size)
        // Revenir aux paramètres d'origine supprime le changement.
        assertTrue(second.edited(edit()).changes.isEmpty())
    }

    @Test
    fun a_started_round_keeps_its_draft_when_only_variants_or_target_change() {
        val started = game.copy(draft = PapayooRoundDraft(PapayooSuit.HEARTS, mapOf(CAMILLE to 20)))
        assertEquals(started.draft, PapayooGameEditing.draftAfter(edit(variants = bets), started))
        assertEquals(
            PapayooRoundDraft(PapayooSuit.HEARTS),
            PapayooGameEditing.draftAfter(edit(variants = PapayooVariants(grandSlam = true)), started),
        )
        // La cible ne touche pas au début de manche.
        assertEquals(started.draft, PapayooGameEditing.draftAfter(edit(variants = bets, target = 400), started))
        assertEquals(PapayooRoundDraft.EMPTY, PapayooGameEditing.draftAfter(edit(players = FOUR_PLAYERS), started))
        val entered = game.copy(entry = PapayooEntryDraft(trickPoints = mapOf(CAMILLE to 20)))
        assertTrue(entered.isRoundStarted)
        assertEquals(entered.entry, PapayooGameEditing.entryAfter(edit(variants = bets, target = 400), entered))
        assertEquals(PapayooEntryDraft.EMPTY, PapayooGameEditing.entryAfter(edit(players = FOUR_PLAYERS), entered))
        assertFalse(PapayooGameEditing.keepsDraft(edit(dealer = SAM), started))
        assertFalse(PapayooGameEditing.keepsDraft(edit(rotation = PapayooDealerRotation.COUNTERCLOCKWISE), started))
    }

    @Test
    fun a_draft_without_the_bet_variant_only_keeps_the_suit() {
        val draft = PapayooRoundDraft(PapayooSuit.HEARTS, mapOf(CAMILLE to 20))
        assertEquals(PapayooRoundDraft(PapayooSuit.HEARTS), PapayooGameEditing.playableDraft(game.copy(draft = draft)))
        // La variante compte pour la prochaine manche, pas à la création de la partie.
        val betsAdded = game.edited(edit(variants = bets)).copy(draft = draft)
        assertEquals(draft, PapayooGameEditing.playableDraft(betsAdded))
        val betsRemoved = game.copy(setup = setup.copy(variants = bets)).edited(edit()).copy(draft = draft)
        assertEquals(PapayooRoundDraft(PapayooSuit.HEARTS), PapayooGameEditing.playableDraft(betsRemoved))
    }

    @Test
    fun a_draft_with_the_bet_of_an_absent_player_is_erased() {
        val four = game.edited(edit(players = FOUR_PLAYERS, variants = bets))
        val present = PapayooRoundDraft(PapayooSuit.HEARTS, mapOf(SAM to 0))
        assertEquals(present, PapayooGameEditing.playableDraft(four.copy(draft = present)))
        val absent = present.copy(bets = mapOf(SAM to 0, LEA to 20))
        assertEquals(PapayooRoundDraft.EMPTY, PapayooGameEditing.playableDraft(four.copy(draft = absent)))
    }

    @Test
    fun changes_must_follow_the_rounds() {
        val change = PapayooSetupChange(beforeRound = 5, setup = setup)
        assertRefused("après la prochaine manche") {
            PapayooGameEngine.progress(setup, game.records, 350, listOf(change))
        }
        assertRefused("numérotées à partir de 1") { PapayooSetupChange(beforeRound = 0, setup = setup) }
    }

    @Test
    fun a_second_edit_starts_again_from_the_target_before_the_first_one() {
        val first = game.edited(edit(target = 500))
        assertEquals(350, PapayooGameEditing.base(first).target)
        val change = first.edited(edit(target = 400)).changes.single()
        assertEquals(350 to 400, change.previousTarget to change.target)
        // Revenir à la cible d'origine supprime le changement.
        assertNull(PapayooGameEditing.change(edit(target = 350), first))
    }

    @Test
    fun a_table_left_empty_is_refused_without_failing() {
        val errors = PapayooGameEditing.validate(edit(players = emptyList()), game)
        assertEquals(listOf(PapayooEditError.PlayerCount, PapayooEditError.DealerAbsent), errors)
    }
}
