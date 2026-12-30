package com.leclaude.tableurplus.domain.skullking.stats

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.skullking.fixtures.JULIE
import com.leclaude.tableurplus.domain.skullking.fixtures.PAUL
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_GAME
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_SETUP
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.domain.stats.DatedScore
import com.leclaude.tableurplus.domain.stats.GameResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Statistiques de la partie de docs/REGLES.md, « Skull King ». */
class SkullKingPlayerStatsTest {

    private fun game(records: List<SkullKingRoundRecord> = SKULL_KING_GAME, finished: Boolean = true, at: Long = 7) =
        SkullKingSavedGame(
            id = at,
            createdAt = at,
            setup = SKULL_KING_SETUP,
            records = records,
            finish = SkullKingFinishState(at, manual = false).takeIf { finished },
        )

    private fun stats(player: PlayerId, vararg games: SkullKingSavedGame) =
        SkullKingPlayerStats.of(player, games.toList())

    @Test
    fun bidsAreCountedWithTheZeroBidsApart() {
        val camille = stats(CAMILLE, game())
        assertEquals(listOf(6, 2, 2), camille.run { listOf(bidsMade, zeroBids, zeroBidsMade) })
        val paul = stats(PAUL, game())
        assertEquals(listOf(6, 2, 1), paul.run { listOf(bidsMade, zeroBids, zeroBidsMade) })
        val julie = stats(JULIE, game())
        assertEquals(listOf(6, 3, 1), julie.run { listOf(bidsMade, zeroBids, zeroBidsMade) })
    }

    @Test
    fun theAverageBonusCountsEveryRound() {
        assertEquals(4.0, stats(CAMILLE, game()).averageBonus)
        assertEquals(9.0, stats(PAUL, game()).averageBonus)
        assertNull(stats(CAMILLE, game(emptyList(), finished = false)).averageBonus)
        assertNull(stats(CAMILLE).averageBonus)
    }

    /** Camille : 10, 20, 70, −10, 50, −10, 70, −20, 80, −10. */
    @Test
    fun theHighestRoundIsTheBestAndEachScoreHasItsRange() {
        val common = stats(CAMILLE, game()).common
        assertEquals(DatedScore(80, 7), common.bestRound)
        assertEquals(DatedScore(-20, 7), common.worstRound)
        assertEquals(listOf(0, 4, 2, 1, 3, 0), common.distribution)
        assertEquals(
            listOf(null to -50, -40 to -10, 0 to 30, 40 to 60, 70 to 100, 110 to null),
            SkullKingPlayerStats.BINS.ranges,
        )
    }

    @Test
    fun aFinishedGameGivesAPlaceAndARunningOneDoesNot() {
        assertEquals(listOf(GameResult(1, 250, 7)), stats(JULIE, game()).common.results)
        assertEquals(listOf(GameResult(3, 220, 7)), stats(PAUL, game()).common.results)
        val running = stats(PAUL, game(finished = false)).common
        assertEquals(emptyList(), running.results)
        assertEquals(1, running.gamesPlayed)
        assertEquals(10, running.roundsPlayed)
        assertEquals(0, stats(PlayerId(9), game()).common.gamesPlayed)
    }

    @Test
    fun roundsTakenFromAnotherGameAreIgnored() {
        val copy = game(SKULL_KING_GAME.mapIndexed { index, round -> round.copy(inherited = index < 9) }, at = 8)
        val stats = stats(CAMILLE, copy)
        assertEquals(1, stats.common.roundsPlayed)
        assertEquals(0, stats.bidsMade)
        assertEquals(0, stats.zeroBids)
        assertEquals(0.0, stats.averageBonus)
        assertEquals(listOf(GameResult(1, 250, 8)), stats.common.results)
    }
}
