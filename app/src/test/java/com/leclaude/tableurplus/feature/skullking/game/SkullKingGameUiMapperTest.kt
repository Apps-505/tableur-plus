package com.leclaude.tableurplus.feature.skullking.game

import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Partie entière de `REGLES.md`. */
class SkullKingGameUiMapperTest {

    private val end = SkullKingFinishState(at = 2, manual = false)

    private fun map(game: SkullKingSavedGame) = SkullKingGameUiMapper.map(game, SampleGames.players)

    @Test
    fun `a game in progress shows its ranking, rounds and next deal`() {
        val ui = map(SkullKingSampleGames.game(SkullKingSampleGames.fiveRounds))
        assertEquals(listOf("Camille" to 140, "Paul" to 100, "Julie" to 60), ui.ranking.map { it.name to it.total })
        assertEquals(listOf<Int?>(50, 60, -10), ui.ranking.map { it.lastRound })
        assertEquals(listOf(1, 2, 3), ui.ranking.map { it.place })
        assertEquals(SkullKingNextRound(6, 6, dealer = "Julie", starter = "Camille"), ui.next)
        val fourth = listOf(SkullKingRoundCell(-10, 1, 2), SkullKingRoundCell(-10, 2, 1), SkullKingRoundCell(60, 1, 1))
        assertEquals(fourth, ui.rounds[3].cells)
        assertEquals(listOf<Int?>(0, 10, -10, 10, 70, 60), ui.series[2].points)
        assertEquals(listOf<Int?>(10, -20, 20, 60, -10), ui.series[2].rounds)
        assertTrue(ui.winners.isEmpty())
        assertFalse(ui.canTieBreak || ui.finished)
    }

    @Test
    fun `a new game has no last round`() {
        val ui = map(SkullKingSampleGames.game())
        assertTrue(ui.ranking.all { it.lastRound == null && it.place == 1 })
        assertEquals(SkullKingNextRound(1, 1, dealer = "Camille", starter = "Paul"), ui.next)
        assertNull(ui.series.first().rounds.firstOrNull())
    }

    @Test
    fun `a shared victory can be settled, only once every round is played`() {
        val tied = map(SkullKingSampleGames.game(SkullKingSampleGames.tenRounds).copy(finish = end))
        assertEquals(listOf("Camille", "Julie"), tied.winners)
        assertEquals(listOf(1, 1, 3), tied.ranking.map { it.place })
        assertTrue(tied.canTieBreak)
        val resumed = map(SkullKingSampleGames.game(SkullKingSampleGames.tenRounds, roundCount = 11))
        assertFalse(resumed.canTieBreak)
        assertEquals(listOf(11, 10), listOf(resumed.next.number, resumed.next.cards))
        // Arrêtée à la main après une égalité : « Reprendre » suffit, les manches prévues restent à jouer.
        val stopped = SkullKingSampleGames.game(SkullKingSampleGames.fiveRounds.take(1)).copy(finish = end)
        assertFalse(map(stopped.copy(finish = end.copy(manual = true))).canTieBreak)
    }
}
