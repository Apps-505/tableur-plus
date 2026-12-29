package com.leclaude.tableurplus.domain.papayoo.stats

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.SAM
import com.leclaude.tableurplus.domain.papayoo.fixtures.round5
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange
import com.leclaude.tableurplus.domain.stats.DatedScore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PapayooPlayerStatsTest {

    private val setup =
        PapayooGameSetup(
            FIVE_PLAYERS,
            PapayooVariants(grandSlam = true, bet = PapayooBetVariant(PapayooBetPenalty.Fixed())),
        )

    private val original = listOf(
        PapayooRoundRecord(round5(0, 50, 50, 100, 50, papayooHolder = SAM, bets = mapOf(CAMILLE to 0)), target = 300),
        PapayooRoundRecord(round5(250, 0, 0, 0, 0, papayooHolder = CAMILLE), target = 300),
    )

    private fun game(records: List<PapayooRoundRecord>, at: Long, target: Int = 300, finished: Boolean = true) =
        PapayooSavedGame(at, at, setup, records, target, PapayooFinishState(at, manual = false).takeIf { finished })

    private val finished = game(original, at = 100)

    /** Copie de la partie terminée, cible relevée, avec une manche de plus. */
    private val copy = game(
        original.map { it.copy(inherited = true) } +
            PapayooRoundRecord(round5(40, 50, 60, 50, 50, bets = mapOf(CAMILLE to 10)), target = 500),
        at = 200,
        target = 500,
        finished = false,
    )

    @Test
    fun roundsCopiedIntoADuplicatedGameCountOnce() {
        // Manches comptées : 0 (pari réussi), 0 (Grand Chelem), puis 40 + 20 (pari raté).
        val stats = PapayooPlayerStats.of(CAMILLE, listOf(copy, finished))
        assertEquals(3, stats.common.roundsPlayed)
        assertEquals(20.0, stats.common.roundScores?.mean)
        assertEquals(1, stats.roundsWithoutPoints)
        assertEquals(listOf(2, 1), listOf(stats.betsPlaced, stats.betsWon))
        assertEquals(1, stats.grandSlams)
        assertEquals(listOf(2, 0, 0, 1, 0, 0, 0), stats.common.distribution)
    }

    @Test
    fun papayooShareCountsOnlyRoundsWhoseHolderWasEntered() {
        val stats = PapayooPlayerStats.of(CAMILLE, listOf(finished, copy))
        assertEquals(1, stats.papayooTaken)
        assertEquals(2, stats.papayooKnownRounds)
    }

    @Test
    fun bestAndWorstRoundsKeepTheDateOfTheirGame() {
        val stats = PapayooPlayerStats.of(CAMILLE, listOf(copy, finished)).common
        assertEquals(DatedScore(0, 100), stats.bestRound)
        assertEquals(DatedScore(60, 200), stats.worstRound)
    }

    @Test
    fun winsAndPlacesComeFromFinishedGamesInOrder() {
        val lost = game(listOf(PapayooRoundRecord(round5(100, 50, 50, 50, 0), target = 100)), at = 50, target = 100)
        val stats = PapayooPlayerStats.of(CAMILLE, listOf(finished, copy, lost)).common
        assertEquals(3, stats.gamesPlayed)
        assertEquals(listOf(5, 1), stats.results.map { it.place })
        assertEquals(1, stats.wins)
        assertEquals(3.0, stats.averagePlace)
        assertEquals(50.0, stats.averageFinalScore)
    }

    @Test
    fun aPlaceIsDatedFromTheEndOfTheGameNotFromALaterCorrection() {
        val lost = game(listOf(PapayooRoundRecord(round5(100, 50, 50, 50, 0), target = 100)), at = 150, target = 100)
        val stats = PapayooPlayerStats.of(CAMILLE, listOf(finished.copy(lastActivityAt = 900), lost)).common
        assertEquals(listOf(100L to 1, 150L to 5), stats.results.map { it.finishedAt to it.place })
        // Une manche garde la date de la dernière utilisation de sa partie.
        assertEquals(DatedScore(0, 900), stats.bestRound)
    }

    @Test
    fun aPlayerOutsideEveryGameHasEmptyStatistics() {
        val stats = PapayooPlayerStats.of(PlayerId(9), listOf(finished)).common
        assertEquals(0, stats.gamesPlayed)
        assertEquals(0, stats.roundsPlayed)
        assertNull(stats.roundScores)
        assertNull(stats.bestRound)
        assertNull(stats.averagePlace)
        assertNull(stats.averageFinalScore)
    }

    private fun given(giver: PlayerId, holder: PlayerId) =
        round5(50, 50, 50, 50, 50, papayooHolder = holder).copy(papayooGiver = giver)

    private fun revengeGame(at: Long, inherited: Int, vararg rounds: PapayooRoundInput) = PapayooSavedGame(
        id = at,
        createdAt = at,
        setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants(revenge = PapayooRevengeVariant())),
        records = rounds.mapIndexed { index, input -> PapayooRoundRecord(input, 900, inherited = index < inherited) },
        target = 900,
        finish = null,
    )

    @Test
    fun givenPapayoosAndRevengesCountOnlyRoundsPlayedWithTheVariant() {
        val revenges = revengeGame(
            at = 300,
            inherited = 0,
            given(CAMILLE, SAM),
            given(CAMILLE, SAM),
            given(PAUL, SAM),
            given(SAM, CAMILLE),
            given(CAMILLE, CAMILLE),
        )
        val games = listOf(finished, copy, revenges)
        val camille = PapayooPlayerStats.of(CAMILLE, games)
        assertEquals(2 to 5, camille.papayooGiven to camille.papayooGiverKnownRounds)
        assertEquals(0 to 0, camille.revengesTaken to camille.revengesOpened)
        // Sam a reçu trois Papayoos et en a rendu deux d'un coup.
        val sam = PapayooPlayerStats.of(SAM, games)
        assertEquals(1 to 5, sam.papayooGiven to sam.papayooGiverKnownRounds)
        assertEquals(2 to 3, sam.revengesTaken to sam.revengesOpened)
        // Points de vengeance compris dans le score de la manche : 50 + 40.
        assertEquals(DatedScore(90, 300), PapayooPlayerStats.of(CAMILLE, listOf(revenges)).common.worstRound)
        val without = PapayooPlayerStats.of(CAMILLE, listOf(finished))
        assertEquals(
            listOf(0, 0, 0, 0),
            without.run {
                listOf(papayooGiven, papayooGiverKnownRounds, revengesTaken, revengesOpened)
            },
        )
    }

    @Test
    fun aPapayooGivenBackInAGameAndInItsCopyNeverExceedsTheReceivedOnes() {
        val source = revengeGame(at = 300, inherited = 0, given(CAMILLE, SAM), given(SAM, CAMILLE))
        val copied = revengeGame(at = 400, inherited = 1, given(CAMILLE, SAM), given(SAM, CAMILLE))
        val sam = PapayooPlayerStats.of(SAM, listOf(source, copied))
        assertEquals(2 to 2, sam.revengesTaken to sam.revengesOpened)
    }

    @Test
    fun aPlayerWhoLeftKeepsTheirRoundsButHasNoPlace() {
        val four = FIVE_PLAYERS - CAMILLE
        val left = PapayooSetupChange(beforeRound = 3, PapayooGameSetup(four, PapayooVariants.NONE))
        val last = PapayooRoundInput(four.zip(listOf(250, 0, 0, 0)).toMap())
        val game = finished.copy(records = original + PapayooRoundRecord(last, target = 300), changes = listOf(left))
        val camille = PapayooPlayerStats.of(CAMILLE, listOf(game)).common
        assertEquals(1 to 2, camille.gamesPlayed to camille.roundsPlayed)
        assertEquals(emptyList(), camille.results)
        assertEquals(listOf(4), PapayooPlayerStats.of(PAUL, listOf(game)).common.results.map { it.place })
    }
}
