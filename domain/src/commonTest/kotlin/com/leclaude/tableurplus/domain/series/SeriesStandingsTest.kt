package com.leclaude.tableurplus.domain.series

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeriesStandingsTest {

    private val anna = PlayerId(1)
    private val bruno = PlayerId(2)
    private val chloe = PlayerId(3)

    private fun game(
        id: Long,
        vararg scores: Pair<PlayerId, Int>,
        finished: Boolean = true,
        order: ScoreOrder = ScoreOrder.LOWEST_WINS,
    ) = SeriesGame(id, finished, scores.toMap(), winners = emptySet(), order = order)

    @Test
    fun theLowestSumLeadsAndTiesShareTheirPlace() {
        val standings = SeriesStandings.of(
            listOf(game(1, anna to 50, bruno to 30, chloe to 90), game(2, anna to 10, bruno to 30, chloe to -5)),
        )
        assertEquals(2, standings.gamesCounted)
        assertEquals(listOf(anna to 1, bruno to 1, chloe to 3), standings.ranking.map { it.player to it.place })
        assertEquals(listOf(60, 60, 85), standings.ranking.map { it.total })
        assertEquals(42.5, standings.ranking.last().average)
        assertEquals(listOf(anna, bruno), standings.leaders)
        assertTrue(standings.absent.isEmpty())
    }

    @Test
    fun aPlayerWhoMissedAGameIsLeftOutOfTheRanking() {
        val standings = SeriesStandings.of(
            listOf(game(1, anna to 50, bruno to 30, chloe to 5), game(2, anna to 10, bruno to 60)),
        )
        assertEquals(listOf(anna, bruno), standings.ranking.map { it.player })
        assertEquals(SeriesStanding(chloe, total = 5, gamesPlayed = 1, place = null), standings.absent.single())
        assertEquals(5.0, standings.absent.single().average)
    }

    @Test
    fun theHighestSumLeadsWhenTheHighestScoreWins() {
        val highest = ScoreOrder.HIGHEST_WINS
        val dora = PlayerId(4)
        val standings = SeriesStandings.of(
            listOf(
                game(1, anna to 61, bruno to 60, chloe to 20, dora to -5, order = highest),
                game(2, anna to 1, bruno to 2, order = highest),
            ),
        )
        assertEquals(listOf(anna to 1, bruno to 1), standings.ranking.map { it.player to it.place })
        assertEquals(listOf(chloe, dora), standings.absent.map { it.player })
        val first = SeriesStandings.of(listOf(game(1, anna to 60, bruno to 61, chloe to 20, order = highest)))
        assertEquals(listOf(bruno to 1, anna to 2, chloe to 3), first.ranking.map { it.player to it.place })
    }

    @Test
    fun aRunningGameDoesNotCountYet() {
        val running = game(2, anna to 99, chloe to 0, finished = false)
        val standings = SeriesStandings.of(listOf(game(1, anna to 50, bruno to 30), running))
        // Bruno n'est pas dans la partie en cours : il n'est pas encore absent.
        assertEquals(listOf(bruno to 30, anna to 50), standings.ranking.map { it.player to it.total })
        // Chloé n'a encore terminé aucune partie.
        assertEquals(listOf(chloe), standings.absent.map { it.player })
        assertNull(standings.absent.single().average)
    }

    @Test
    fun nobodyLeadsBeforeTheFirstGameIsFinished() {
        val standings = SeriesStandings.of(listOf(game(1, anna to 5, bruno to 3, finished = false)))
        assertEquals(0, standings.gamesCounted)
        assertEquals(listOf<Int?>(null, null), standings.ranking.map { it.place })
        assertTrue(standings.leaders.isEmpty())
        assertTrue(SeriesStandings.of(emptyList()).ranking.isEmpty())
    }

    @Test
    fun aChoiceIsEmptyWithoutAnySeries() {
        assertTrue(SeriesChoice().isEmpty)
        assertFalse(SeriesChoice(created = listOf("Vacances")).isEmpty)
        assertFalse(SeriesChoice(existing = setOf(1)).isEmpty)
    }
}
