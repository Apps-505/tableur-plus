package com.leclaude.tableurplus.feature.papayoo.game

import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange
import com.leclaude.tableurplus.feature.game.DepartedRow
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.round
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PapayooGameUiMapperTest {

    private val records = listOf(round(20, 45, 60, 100, 25), round(12, 30, 48, 40, 120, payooOne = 4))

    @Test
    fun `series are cumulative in seating order`() {
        val ui = PapayooGameUiMapper.map(SampleGames.game(records), SampleGames.players)
        assertEquals(listOf("Camille", "Paul", "Julie", "Sam", "Léa"), ui.players)
        // Camille a le Payoo 1 à la première manche : 20 − 10.
        assertEquals(listOf(0, 10, 22), ui.series[0].points)
        assertEquals(listOf(0, 25, 135), ui.series[4].points)
        assertEquals(listOf(25, 110), ui.series[4].rounds)
        assertEquals(listOf(12, 30, 48, 40, 110), ui.rounds[1].results)
    }

    @Test
    fun `ranking shows last round and remaining points`() {
        val ui = PapayooGameUiMapper.map(SampleGames.game(records), SampleGames.players)
        val first = ui.ranking.first()
        assertEquals("Camille", first.name)
        assertEquals(22, first.total)
        assertEquals(12, first.lastRound)
        assertEquals(328, first.remaining)
        assertFalse(ui.finished)
    }

    @Test
    fun `next round and dealer follow the game`() {
        val ui = PapayooGameUiMapper.map(SampleGames.game(records), SampleGames.players)
        assertEquals(3, ui.nextRound)
        assertEquals("Léa", ui.nextDealer)
    }

    @Test
    fun `a finished game shows its winners`() {
        val game = SampleGames.game(records).copy(finish = PapayooFinishState(at = 1, manual = true))
        val ui = PapayooGameUiMapper.map(game, SampleGames.players)
        assertTrue(ui.finished)
        assertEquals(listOf("Camille"), ui.winners)
    }

    @Test
    fun `changes show in the table and a player who left is out of the ranking`() {
        val ids = SampleGames.ids
        val change = PapayooSetupChange(
            beforeRound = 3,
            setup = PapayooGameSetup(ids.take(4), PapayooVariants.NONE, firstDealer = ids[0]),
            previousTarget = 350,
            target = 400,
        )
        val next = PapayooRoundInput(trickPoints = ids.take(4).zip(listOf(50, 50, 50, 100)).toMap())
        val game = SampleGames.game(records).let {
            it.copy(target = 400, changes = listOf(change), records = it.records + PapayooRoundRecord(next, 400))
        }
        val ui = PapayooGameUiMapper.map(game, SampleGames.players)
        assertEquals(
            listOf(
                PapayooChangeItem.Target(350, 400),
                PapayooChangeItem.Departure("Léa"),
                PapayooChangeItem.Variants(emptyList()),
                PapayooChangeItem.Dealer("Camille"),
            ),
            ui.changes.single().items,
        )
        assertEquals(4, ui.ranking.size)
        assertEquals(listOf(DepartedRow(ids[4], "Léa", 4, 135)), ui.departed)
        assertEquals(listOf(0, 25, 135, null), ui.series[4].points)
        assertEquals(listOf(50, 50, 50, 100, null), ui.rounds[2].results)
        assertEquals(null, ui.series[4].rounds[2])
    }

    @Test
    fun `possible revenges show until the game ends, and the ones taken under their round`() {
        val game = SampleGames.revengeGame(0 to 3, 3 to 0, 1 to 2, 1 to 2, points = 30)
        val ui = PapayooGameUiMapper.map(game, SampleGames.players)
        assertEquals(listOf(PapayooRevengeRow(avenger = 2, culprit = 1, points = 60)), ui.revenges)
        assertEquals(
            listOf(null, PapayooRevengeRow(avenger = 3, culprit = 0, points = 30), null, null),
            ui.rounds.map { it.revenge },
        )
        val finished = game.copy(finish = PapayooFinishState(at = 1, manual = true))
        assertEquals(emptyList(), PapayooGameUiMapper.map(finished, SampleGames.players).revenges)
    }
}
