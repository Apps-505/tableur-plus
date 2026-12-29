package com.leclaude.tableurplus.domain.papayoo.model

import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.JULIE
import com.leclaude.tableurplus.domain.papayoo.fixtures.LEA
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.SAM
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PapayooEntryDraftTest {

    @Test
    fun the_input_mode_and_the_shown_player_do_not_start_the_entry() {
        assertTrue(PapayooEntryDraft.EMPTY.isEmpty)
        assertTrue(PapayooEntryDraft(detailed = true, detailPlayer = PAUL).isEmpty)
        // Un Payoo coché puis décoché laisse un joueur sans carte.
        assertTrue(PapayooEntryDraft(payoos = mapOf(PAUL to emptySet())).isEmpty)
    }

    @Test
    fun anything_entered_starts_the_entry() {
        listOf(
            PapayooEntryDraft(trickPoints = mapOf(PAUL to 0)),
            PapayooEntryDraft(payoos = mapOf(CAMILLE to emptySet(), PAUL to setOf(3))),
            PapayooEntryDraft(papayooHolder = PAUL),
            PapayooEntryDraft(payooOneHolder = PAUL),
            PapayooEntryDraft(detailPapayooHolder = PAUL),
            PapayooEntryDraft(papayooGiver = PAUL),
        ).forEach { assertFalse(it.isEmpty, "$it") }
    }

    @Test
    fun every_player_named_in_the_entry_is_known() {
        assertEquals(emptySet(), PapayooEntryDraft.EMPTY.players)
        val entry = PapayooEntryDraft(
            trickPoints = mapOf(CAMILLE to 10),
            payoos = mapOf(PAUL to setOf(3)),
            papayooHolder = JULIE,
            detailPlayer = SAM,
            papayooGiver = LEA,
        )
        assertEquals(FIVE_PLAYERS.toSet(), entry.players)
        assertEquals(setOf(PAUL, SAM), PapayooEntryDraft(payooOneHolder = PAUL, detailPapayooHolder = SAM).players)
    }
}
