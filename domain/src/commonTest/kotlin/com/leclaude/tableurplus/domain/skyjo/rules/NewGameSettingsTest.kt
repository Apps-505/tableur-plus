package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.skyjo.model.GameEnd
import com.leclaude.tableurplus.domain.skyjo.model.GameMode
import com.leclaude.tableurplus.domain.skyjo.model.GameSettings
import com.leclaude.tableurplus.domain.skyjo.model.RoundDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NewGameSettingsTest {

    private val players = listOf(A, B, C)

    private fun game(id: Long, activity: Long, settings: GameSettings, changes: List<SetupChange> = emptyList()) =
        SavedGame(
            id = id,
            createdAt = 0,
            setup = GameSetup(players, settings),
            records = emptyList(),
            finish = null,
            lastActivityAt = activity,
            changes = changes,
        )

    @Test
    fun blankSettingsAreTheClassicMode() {
        assertEquals(NewGameSettings(emptyList(), GameMode.CLASSIC.settings), NewGameSettings.BLANK)
        assertNull(NewGameSettings.fromLast(emptyList()))
    }

    @Test
    fun theLastUsedGameIsProposedAsItWasAtTheEnd() {
        val longer = GameSettings(GameEnd.PointLimit(150))
        val edited = SetupChange(beforeRound = 1, setup = GameSetup(listOf(C, A), longer))
        val games = listOf(
            game(1, activity = 9, settings = CLASSIC, changes = listOf(edited)),
            game(2, activity = 5, settings = GameMode.SURVIVAL.settings),
        )
        assertEquals(NewGameSettings(listOf(C, A), longer), NewGameSettings.fromLast(games))
    }

    @Test
    fun aDraftIsDroppedWhenOneOfItsPlayersIsOut() {
        val draft = RoundDraft(mapOf(A to 4), closer = B)
        val started = game(1, activity = 1, settings = CLASSIC).copy(draft = draft)
        assertEquals(draft, started.validDraft)
        val withoutB = started.copy(changes = listOf(SetupChange(1, GameSetup(listOf(A, C), CLASSIC))))
        assertEquals(RoundDraft.EMPTY, withoutB.validDraft)
    }
}
