package com.leclaude.tableurplus.domain.games

import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SavedGameTest {
    private val seats = listOf(PlayerId(3), PlayerId(1), PlayerId(2))

    private fun papayoo(finish: PapayooFinishState?) = SavedGame.Papayoo(
        PapayooSavedGame(
            id = 7,
            createdAt = 10,
            setup = PapayooGameSetup(seats, PapayooVariants.NONE),
            records = emptyList(),
            target = 350,
            finish = finish,
            lastActivityAt = 20,
        ),
    )

    private fun skyjo(finish: SkyjoFinishState?) = SavedGame.Skyjo(
        SkyjoSavedGame(
            id = 7,
            createdAt = 10,
            setup = SkyjoGameSetup(seats, SkyjoGameMode.CLASSIC.settings),
            records = emptyList(),
            finish = finish,
            lastActivityAt = 20,
        ),
    )

    @Test
    fun everyGameGivesItsCommonData() {
        val games = listOf(papayoo(finish = null), skyjo(finish = null))
        assertEquals(GameType.entries, games.map { it.type })
        games.forEach {
            assertEquals(listOf(7L, 10L, 20L), listOf(it.id, it.createdAt, it.lastActivityAt))
            assertEquals(seats, it.firstSeats)
            assertEquals(seats, it.allPlayers)
            assertEquals(seats.associateWith { 1 }, it.places)
            assertNull(it.finishedAt)
            assertNull(it.sourceGameId)
            assertEquals(20, it.changedAt)
            assertEquals(ScoreOrder.LOWEST_WINS, it.scoreOrder)
        }
    }

    @Test
    fun theLastChangeIncludesTheEnd() {
        listOf(15L to 20L, 30L to 30L).forEach { (end, changed) ->
            listOf(papayoo(PapayooFinishState(end, manual = true)), skyjo(SkyjoFinishState(end, manual = true)))
                .forEach {
                    assertEquals(end, it.finishedAt)
                    assertEquals(changed, it.changedAt)
                }
        }
    }
}
