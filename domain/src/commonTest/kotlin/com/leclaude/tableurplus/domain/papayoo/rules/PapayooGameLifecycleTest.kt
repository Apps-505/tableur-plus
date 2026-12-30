package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.round5
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PapayooGameLifecycleTest {

    private val setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE)
    private val records = listOf(PapayooRoundRecord(round5(10, 20, 30, 150, 40), target = 150))
    private val reached = PapayooGameEngine.progress(setup, records, currentTarget = 150)
    private val running = PapayooGameEngine.progress(setup, records, currentTarget = 300)

    @Test
    fun reaching_the_target_finishes_the_game() {
        assertEquals(
            PapayooFinishState(at = 42, manual = false),
            PapayooGameLifecycle.finishAfterChange(reached, null, now = 42),
        )
    }

    @Test
    fun an_existing_finish_keeps_its_date() {
        val finish = PapayooFinishState(at = 1, manual = false)
        assertEquals(finish, PapayooGameLifecycle.finishAfterChange(reached, finish, now = 42))
    }

    @Test
    fun a_correction_below_the_target_reopens_a_game_finished_by_the_target() {
        assertNull(
            PapayooGameLifecycle.finishAfterChange(running, PapayooFinishState(at = 1, manual = false), now = 42),
        )
    }

    @Test
    fun a_manual_finish_is_kept() {
        val manual = PapayooFinishState(at = 1, manual = true)
        assertEquals(manual, PapayooGameLifecycle.finishAfterChange(running, manual, now = 42))
    }

    @Test
    fun resuming_needs_a_target_above_every_score() {
        assertEquals(151, PapayooGameLifecycle.minimumTarget(reached))
        assertEquals(200, PapayooGameLifecycle.targetForResume(reached, requested = 200))
        assertEquals(151, PapayooGameLifecycle.targetForResume(reached, requested = 151))
        assertFailsWith<IllegalArgumentException> { PapayooGameLifecycle.targetForResume(reached, requested = null) }
        assertFailsWith<IllegalArgumentException> { PapayooGameLifecycle.targetForResume(reached, requested = 150) }
        assertEquals(300, PapayooGameLifecycle.targetForResume(running, requested = null))
    }

    @Test
    fun saved_game_exposes_its_progress() {
        val game = PapayooSavedGame(
            id = 7,
            createdAt = 0,
            setup = setup,
            records = records,
            target = 150,
            finish = PapayooFinishState(at = 1, manual = false),
        )
        assertTrue(game.isFinished)
        assertTrue(game.progress.isTargetReached)
        assertFalse(game.copy(finish = null).isFinished)
    }

    @Test
    fun the_current_game_is_the_unfinished_game_used_last() {
        fun game(id: Long, createdAt: Long, lastActivityAt: Long, finished: Boolean = false) = PapayooSavedGame(
            id = id,
            createdAt = createdAt,
            setup = setup,
            records = emptyList(),
            target = 300,
            finish = if (finished) PapayooFinishState(at = lastActivityAt, manual = true) else null,
            lastActivityAt = lastActivityAt,
        )
        val older = game(1, createdAt = 10, lastActivityAt = 500)
        val newer = game(2, createdAt = 20, lastActivityAt = 30)
        val finished = game(3, createdAt = 30, lastActivityAt = 900, finished = true)
        assertEquals(1L, PapayooGameLifecycle.current(listOf(finished, newer, older))?.id)
        assertNull(PapayooGameLifecycle.current(listOf(finished)))
    }

    @Test
    fun a_round_is_started_as_soon_as_its_beginning_or_its_end_is_entered() {
        val game = PapayooSavedGame(1, createdAt = 0, setup, records, target = 300, finish = null)
        assertFalse(game.isRoundStarted)
        assertTrue(game.copy(draft = PapayooRoundDraft(papayooSuit = PapayooSuit.CLUBS)).isRoundStarted)
        assertTrue(game.copy(entry = PapayooEntryDraft(papayooHolder = CAMILLE)).isRoundStarted)
    }

    /** Cible relevée de 100 à 200 : la manche corrigée garde 100, la suivante vaut pour 200. */
    @Test
    fun the_preview_uses_the_target_of_the_round() {
        val game = PapayooSavedGame(
            id = 1,
            createdAt = 0,
            setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants(exactScore = true)),
            records = listOf(PapayooRoundRecord(round5(90, 40, 40, 40, 40), target = 100)),
            target = 200,
            finish = null,
        )
        val corrected = PapayooGameLifecycle.preview(game, round5(100, 20, 30, 50, 50), correction = true)
        assertEquals(1, corrected.number)
        assertEquals(mapOf(CAMILLE to PapayooHalving(from = 100, to = 50)), corrected.halvings)
        val next = PapayooGameLifecycle.preview(game, round5(110, 60, 30, 30, 20), correction = false)
        assertEquals(2, next.number)
        assertEquals(mapOf(CAMILLE to PapayooHalving(from = 200, to = 100)), next.halvings)
        assertEquals(100, next.totalsAfter.getValue(PAUL))
    }

    /** Score exact activé après la première manche : il vaut pour la suivante, pas pour la correction. */
    @Test
    fun the_preview_uses_the_variants_of_the_round() {
        val game = PapayooSavedGame(
            id = 1,
            createdAt = 0,
            setup = setup,
            records = listOf(PapayooRoundRecord(round5(90, 40, 40, 40, 40), target = 200)),
            target = 200,
            finish = null,
            changes = listOf(PapayooSetupChange(2, setup.copy(variants = PapayooVariants(exactScore = true)))),
        )
        val next = PapayooGameLifecycle.preview(game, round5(110, 60, 30, 30, 20), correction = false)
        assertEquals(mapOf(CAMILLE to PapayooHalving(from = 200, to = 100)), next.halvings)
        val corrected = PapayooGameLifecycle.preview(game, round5(200, 0, 0, 0, 50), correction = true)
        assertEquals(emptyMap(), corrected.halvings)
    }
}
