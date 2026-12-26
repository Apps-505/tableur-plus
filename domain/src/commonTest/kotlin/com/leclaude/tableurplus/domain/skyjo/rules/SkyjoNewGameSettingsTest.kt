package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.skyjo.model.GameEnd
import com.leclaude.tableurplus.domain.skyjo.model.GameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SkyjoNewGameSettingsTest {

    private val players = listOf(A, B, C)

    private fun game(id: Long, activity: Long, settings: SkyjoGameSettings, changes: List<SetupChange> = emptyList()) =
        SkyjoSavedGame(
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
        assertEquals(SkyjoNewGameSettings(emptyList(), GameMode.CLASSIC.settings), SkyjoNewGameSettings.BLANK)
        assertNull(SkyjoNewGameSettings.fromLast(emptyList()))
    }

    @Test
    fun theLastUsedGameIsProposedAsItWasAtTheEnd() {
        val longer = SkyjoGameSettings(GameEnd.PointLimit(150))
        val edited = SetupChange(beforeRound = 1, setup = GameSetup(listOf(C, A), longer))
        val games = listOf(
            game(1, activity = 9, settings = CLASSIC, changes = listOf(edited)),
            game(2, activity = 5, settings = GameMode.SURVIVAL.settings),
        )
        assertEquals(SkyjoNewGameSettings(listOf(C, A), longer), SkyjoNewGameSettings.fromLast(games))
    }

    @Test
    fun aDraftIsDroppedWhenOneOfItsPlayersIsOut() {
        val draft = SkyjoRoundDraft(mapOf(A to 4), closer = B)
        val started = game(1, activity = 1, settings = CLASSIC).copy(draft = draft)
        assertEquals(draft, started.validDraft)
        val withoutB = started.copy(changes = listOf(SetupChange(1, GameSetup(listOf(A, C), CLASSIC))))
        assertEquals(SkyjoRoundDraft.EMPTY, withoutB.validDraft)
    }
}
