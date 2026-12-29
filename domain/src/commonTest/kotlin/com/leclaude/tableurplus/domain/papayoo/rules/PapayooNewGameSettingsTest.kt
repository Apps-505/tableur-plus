package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariantChoice
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PapayooNewGameSettingsTest {

    private val slam = PapayooVariants(grandSlam = true)

    private fun game(id: Long, usedAt: Long, setup: PapayooGameSetup, changes: List<PapayooSetupChange> = emptyList()) =
        PapayooSavedGame(
            id = id,
            createdAt = id,
            setup = setup,
            records = emptyList(),
            target = 500,
            finish = null,
            lastActivityAt = usedAt,
            changes = changes,
        )

    @Test
    fun without_any_game_there_is_nothing_to_repeat() {
        assertNull(PapayooNewGameSettings.fromLast(emptyList()))
        assertEquals(350, PapayooNewGameSettings.BLANK.target)
        assertEquals(emptyList(), PapayooNewGameSettings.BLANK.players)
    }

    @Test
    fun the_game_used_last_is_repeated() {
        val used = game(1, usedAt = 90, setup = PapayooGameSetup(FIVE_PLAYERS, slam, FIVE_PLAYERS[2]))
        val newer = game(2, usedAt = 20, setup = PapayooGameSetup(FIVE_PLAYERS.take(3), PapayooVariants.NONE))
        val expected =
            PapayooNewGameSettings(FIVE_PLAYERS, 500, PapayooVariantChoice(true, slam), PapayooDealerRotation.CLOCKWISE)
        assertEquals(expected, PapayooNewGameSettings.fromLast(listOf(newer, used)))
    }

    @Test
    fun changes_made_during_the_game_are_kept() {
        val after = PapayooGameSetup(
            FIVE_PLAYERS.take(4).reversed(),
            slam,
            dealerRotation = PapayooDealerRotation.COUNTERCLOCKWISE,
        )
        val changed =
            game(1, 1, PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE), listOf(PapayooSetupChange(1, after)))
        val settings = PapayooNewGameSettings.fromLast(listOf(changed))
        assertEquals(after.players, settings?.players)
        assertEquals(PapayooVariantChoice(true, slam), settings?.variants)
        assertEquals(PapayooDealerRotation.COUNTERCLOCKWISE, settings?.dealerRotation)
    }

    @Test
    fun variants_of_an_older_game_stay_in_reserve() {
        val older = game(1, usedAt = 1, setup = PapayooGameSetup(FIVE_PLAYERS, slam))
        val last = game(2, usedAt = 2, setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE))
        assertEquals(PapayooVariantChoice(false, slam), PapayooNewGameSettings.fromLast(listOf(older, last))?.variants)
    }

    @Test
    fun without_any_variant_in_the_past_nothing_is_in_reserve() {
        val plain = game(1, usedAt = 1, setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE))
        assertEquals(
            PapayooVariantChoice(enabled = false, PapayooVariants.NONE),
            PapayooNewGameSettings.fromLast(listOf(plain))?.variants,
        )
    }

    @Test
    fun the_last_game_is_the_one_used_last_then_the_most_recent() {
        val setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE)
        val games = listOf(game(1, usedAt = 9, setup), game(2, usedAt = 9, setup), game(3, usedAt = 5, setup))
        assertEquals(2, PapayooNewGameSettings.last(games)?.id)
        assertNull(PapayooNewGameSettings.last(emptyList()))
    }
}
