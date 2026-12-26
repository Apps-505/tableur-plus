package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SkyjoNewGameSettingsTest {

    private val players = listOf(A, B, C)

    private fun game(
        id: Long,
        activity: Long,
        settings: SkyjoGameSettings,
        changes: List<SkyjoSetupChange> = emptyList(),
    ) = SkyjoSavedGame(
        id = id,
        createdAt = 0,
        setup = SkyjoGameSetup(players, settings),
        records = emptyList(),
        finish = null,
        lastActivityAt = activity,
        changes = changes,
    )

    @Test
    fun blankSettingsAreTheClassicMode() {
        assertEquals(SkyjoNewGameSettings(emptyList(), SkyjoGameMode.CLASSIC.settings), SkyjoNewGameSettings.BLANK)
        assertNull(SkyjoNewGameSettings.fromLast(emptyList()))
    }

    @Test
    fun theLastUsedGameIsProposedAsItWasAtTheEnd() {
        val longer = SkyjoGameSettings(SkyjoGameEnd.PointLimit(150))
        val edited = SkyjoSetupChange(beforeRound = 1, setup = SkyjoGameSetup(listOf(C, A), longer))
        val games = listOf(
            game(1, activity = 9, settings = CLASSIC, changes = listOf(edited)),
            game(2, activity = 5, settings = SkyjoGameMode.SURVIVAL.settings),
        )
        assertEquals(SkyjoNewGameSettings(listOf(C, A), longer), SkyjoNewGameSettings.fromLast(games))
    }

    @Test
    fun aDraftIsDroppedWhenOneOfItsPlayersIsOut() {
        val draft = SkyjoRoundDraft(mapOf(A to 4), closer = B)
        val started = game(1, activity = 1, settings = CLASSIC).copy(draft = draft)
        assertEquals(draft, started.validDraft)
        val withoutB = started.copy(changes = listOf(SkyjoSetupChange(1, SkyjoGameSetup(listOf(A, C), CLASSIC))))
        assertEquals(SkyjoRoundDraft.EMPTY, withoutB.validDraft)
    }
}
