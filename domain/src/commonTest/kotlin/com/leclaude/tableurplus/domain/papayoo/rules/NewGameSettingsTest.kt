package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.model.DealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.VariantChoice
import com.leclaude.tableurplus.domain.papayoo.model.Variants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NewGameSettingsTest {

    private val slam = Variants(grandSlam = true)

    private fun game(id: Long, usedAt: Long, setup: GameSetup, changes: List<SetupChange> = emptyList()) = SavedGame(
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
        assertNull(NewGameSettings.fromLast(emptyList()))
        assertEquals(350, NewGameSettings.BLANK.target)
        assertEquals(emptyList(), NewGameSettings.BLANK.players)
    }

    @Test
    fun the_game_used_last_is_repeated() {
        val used = game(1, usedAt = 90, setup = GameSetup(FIVE_PLAYERS, slam, FIVE_PLAYERS[2]))
        val newer = game(2, usedAt = 20, setup = GameSetup(FIVE_PLAYERS.take(3), Variants.NONE))
        val expected = NewGameSettings(FIVE_PLAYERS, 500, VariantChoice(true, slam), DealerRotation.CLOCKWISE)
        assertEquals(expected, NewGameSettings.fromLast(listOf(newer, used)))
    }

    @Test
    fun changes_made_during_the_game_are_kept() {
        val after = GameSetup(
            FIVE_PLAYERS.take(4).reversed(),
            slam,
            dealerRotation = DealerRotation.COUNTERCLOCKWISE,
        )
        val changed = game(1, 1, GameSetup(FIVE_PLAYERS, Variants.NONE), listOf(SetupChange(1, after)))
        val settings = NewGameSettings.fromLast(listOf(changed))
        assertEquals(after.players, settings?.players)
        assertEquals(VariantChoice(true, slam), settings?.variants)
        assertEquals(DealerRotation.COUNTERCLOCKWISE, settings?.dealerRotation)
    }

    @Test
    fun variants_of_an_older_game_stay_in_reserve() {
        val older = game(1, usedAt = 1, setup = GameSetup(FIVE_PLAYERS, slam))
        val last = game(2, usedAt = 2, setup = GameSetup(FIVE_PLAYERS, Variants.NONE))
        assertEquals(VariantChoice(false, slam), NewGameSettings.fromLast(listOf(older, last))?.variants)
    }
}
