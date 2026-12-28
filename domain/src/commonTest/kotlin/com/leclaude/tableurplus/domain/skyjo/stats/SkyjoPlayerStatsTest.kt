package com.leclaude.tableurplus.domain.skyjo.stats

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.skyjo.rules.A
import com.leclaude.tableurplus.domain.skyjo.rules.B
import com.leclaude.tableurplus.domain.skyjo.rules.C
import com.leclaude.tableurplus.domain.skyjo.rules.D
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange
import com.leclaude.tableurplus.domain.skyjo.rules.round
import com.leclaude.tableurplus.domain.stats.DatedScore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkyjoPlayerStatsTest {

    private val house = SkyjoGameMode.SKYJOBAR.settings

    private fun game(
        settings: SkyjoGameSettings,
        vararg rounds: SkyjoRoundRecord,
        finished: Boolean = true,
        at: Long = 0,
        changes: List<SkyjoSetupChange> = emptyList(),
    ) = SkyjoSavedGame(
        id = at,
        createdAt = at,
        setup = SkyjoGameSetup(listOf(A, B, C), settings),
        records = rounds.toList(),
        finish = SkyjoFinishState(at, manual = true).takeIf { finished },
        changes = changes,
    )

    /** A : 5 − 5 = 0 (réussie), 60 (ratée), 40 (Sauvetage : 100 → 50). B : 25 (palier : 15), 10 (encore 25), 20. */
    private val played = arrayOf(
        round(A to 5, B to 25, C to 30),
        round(A to 30, B to 10, C to 20),
        round(B to 20, A to 40, C to 45),
    )

    @Test
    fun roundScoresAreTheRetainedOnesBeforeRescueAndMilestones() {
        val stats = SkyjoPlayerStats.of(A, listOf(game(house, *played, at = 7)))
        assertEquals(3, stats.common.roundsPlayed)
        assertEquals(DatedScore(0, 7), stats.common.bestRound)
        assertEquals(DatedScore(60, 7), stats.common.worstRound)
        assertEquals(listOf(1, 0, 0, 0, 1, 1, 0), stats.common.distribution)
        assertEquals(1, stats.rescues)
        assertEquals(2, SkyjoPlayerStats.of(B, listOf(game(house, *played))).milestones)
    }

    @Test
    fun closingsAreCountedWithTheirSuccess() {
        val stats = SkyjoPlayerStats.of(A, listOf(game(house, *played)))
        assertEquals(2, stats.closings)
        assertEquals(1, stats.successfulClosings)
        assertEquals(0, SkyjoPlayerStats.of(C, listOf(game(house, *played))).closings)
    }

    @Test
    fun aKitCountsOnlyWhenARoundRemainsToPlay() {
        // C a le plus haut score des manches 1 et 3, A celui de la manche 2.
        assertEquals(1, SkyjoPlayerStats.of(A, listOf(game(house, *played))).kitsReceived)
        assertEquals(1, SkyjoPlayerStats.of(C, listOf(game(house, *played))).kitsReceived)
        assertEquals(2, SkyjoPlayerStats.of(C, listOf(game(house, *played, finished = false))).kitsReceived)
    }

    @Test
    fun eliminationsAreCountedAndMissedRoundsAreNot() {
        val survival = SkyjoGameSettings(SkyjoGameEnd.PointLimit(100), SkyjoVariants(survival = true))
        val game = game(survival, round(A to 5, B to 9, C to 120), round(A to 1, B to 4), finished = false)
        val stats = SkyjoPlayerStats.of(C, listOf(game))
        assertEquals(1, stats.eliminations)
        assertEquals(1, stats.common.roundsPlayed)
    }

    @Test
    fun winsPlacesAndFinalScoresComeFromFinishedGamesInOrder() {
        val won = game(house, round(A to 1, B to 20, C to 30), at = 2)
        val lost = game(house, round(A to 20, B to 10, C to 12), at = 1)
        val inProgress = game(house, round(A to 1, B to 2, C to 3), finished = false, at = 3)
        val stats = SkyjoPlayerStats.of(A, listOf(won, inProgress, lost)).common
        assertEquals(3, stats.gamesPlayed)
        assertEquals(1, stats.wins)
        assertEquals(listOf(3, 1), stats.results.map { it.place })
        assertEquals(2.0, stats.averagePlace)
        assertEquals(18.0, stats.averageFinalScore)
    }

    @Test
    fun aPlaceIsDatedFromTheEndOfTheGameNotFromALaterCorrection() {
        val corrected = game(house, round(A to 1, B to 20, C to 30), at = 1).copy(lastActivityAt = 9)
        val next = game(house, round(A to 20, B to 10, C to 12), at = 2)
        val stats = SkyjoPlayerStats.of(A, listOf(corrected, next)).common
        assertEquals(listOf(1L to 1, 2L to 3), stats.results.map { it.finishedAt to it.place })
        // Une manche garde la date de la dernière utilisation de sa partie.
        assertEquals(DatedScore(-4, 9), stats.bestRound)
    }

    @Test
    fun roundsCopiedIntoADuplicatedGameCountOnce() {
        val copy = game(house, *played.map { it.copy(inherited = true) }.toTypedArray(), finished = false)
        assertEquals(3, SkyjoPlayerStats.of(A, listOf(game(house, *played), copy)).common.roundsPlayed)
        assertNull(SkyjoPlayerStats.of(A, listOf(copy)).common.roundScores)
    }

    @Test
    fun arrivalScoresAndDeparturesStayOutOfRoundsAndPlaces() {
        val change = SkyjoSetupChange(2, SkyjoGameSetup(listOf(A, B, D), house), arrivals = mapOf(D to 40))
        val rounds = arrayOf(round(A to 1, B to 2, C to 3), round(A to 1, B to 4, D to 6))
        val games = listOf(game(house, *rounds, changes = listOf(change)))
        assertEquals(6.0, SkyjoPlayerStats.of(D, games).common.roundScores?.mean)
        val departed = SkyjoPlayerStats.of(C, games).common
        assertEquals(1, departed.gamesPlayed)
        assertTrue(departed.results.isEmpty())
        assertNull(departed.averagePlace)
    }
}
