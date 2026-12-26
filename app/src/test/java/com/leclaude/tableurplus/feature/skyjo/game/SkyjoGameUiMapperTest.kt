package com.leclaude.tableurplus.feature.skyjo.game

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoClosing
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.SkyjoGames.round
import kotlinx.coroutines.flow.map
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkyjoGameUiMapperTest {

    private fun map(game: SkyjoSavedGame) = SkyjoGameUiMapper.map(game, SampleGames.players)

    @Test
    fun `an eliminated player is marked and the curve stops`() {
        val ui = map(SkyjoGames.survival())
        val paul = ui.ranking.last()
        assertEquals("Paul", paul.name)
        assertEquals(2, paul.eliminatedAt)
        assertNull(paul.lastRound)
        assertEquals(listOf(0, 52, 110, null), ui.series[1].points)
        assertNull(ui.rounds.last().cells[1])
        assertTrue(assertNotNull(ui.rounds[1].cells[1]).eliminated)
    }

    @Test
    fun `cells show what happened`() {
        val classic = SkyjoGames.game(SkyjoGameMode.SKYJOBAR.settings, round(40, 25, 60, 61))
        val cells = map(classic).rounds.single().cells
        assertEquals(SkyjoRoundCell(80, SkyjoClosing.FAILURE), cells[0])
        assertEquals(SkyjoRoundCell(25, milestoneBonus = -10), cells[1])
        val rescued = map(SkyjoGames.game(SkyjoGameMode.SKYJOBAR.settings, round(1, 60, 5, 5), round(1, 40, 5, 6)))
        assertEquals(SkyjoRoundCell(40, rescued = true), rescued.rounds.last().cells[1])
        assertEquals(0.5f, rescued.ranking.last().progress)
    }

    @Test
    fun `kits are shown on their holders until the game is over`() {
        val game = SkyjoGames.game(SkyjoGameMode.SKYJOBAR.settings, round(4, 30, 30, 18))
        val kits = map(game.copy(usedKits = setOf(ids[2]))).ranking.associate { it.name to it.kitUsed }
        assertEquals(mapOf("Camille" to null, "Sam" to null, "Paul" to false, "Julie" to true), kits)
        val finished = map(game.copy(finish = SkyjoFinishState(at = 5, manual = true)))
        assertTrue(finished.ranking.all { it.kitUsed == null })
        assertEquals(listOf("Camille"), finished.winners)
    }

    @Test
    fun `there is no limit in a game with a number of rounds`() {
        val ui = map(SkyjoGames.game(SkyjoGameSettings(SkyjoGameEnd.RoundCount(5)), round(4, 30, 30, 18)))
        assertEquals(setOf(null), ui.ranking.map { it.progress }.toSet())
    }
}
