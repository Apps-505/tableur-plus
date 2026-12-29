package com.leclaude.tableurplus.domain.papayoo.achievements

import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.round5
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange
import kotlin.test.Test
import kotlin.test.assertEquals

class PapayooAchievementsTest {

    /** [inherited] : nombre de premières manches reprises d'une autre partie. */
    private fun earned(
        rounds: List<PapayooRoundInput>,
        variants: PapayooVariants = PapayooVariants.NONE,
        inherited: Int = 0,
        player: PlayerId = CAMILLE,
    ) = PapayooAchievements.of(
        player,
        PapayooSavedGame(
            id = 1,
            createdAt = 1,
            setup = PapayooGameSetup(FIVE_PLAYERS, variants),
            records = rounds.mapIndexed { index, round -> PapayooRoundRecord(round, 2000, index < inherited) },
            target = 2000,
            finish = null,
        ),
    )

    private val even = round5(50, 50, 50, 50, 50)
    private val nothing = round5(0, 100, 50, 50, 50)
    private val taken = round5(50, 50, 50, 50, 50, papayooHolder = CAMILLE)

    @Test
    fun anOrdinaryRoundGivesNothing() = assertEquals(emptySet(), earned(listOf(even)))

    @Test
    fun allThePointsOfARoundAreASweepWithOrWithoutTheGrandSlam() {
        listOf(PapayooVariants.NONE, PapayooVariants(grandSlam = true)).forEach {
            assertEquals(setOf(Achievement.SWEEP), earned(listOf(round5(250, 0, 0, 0, 0)), it))
        }
        assertEquals(emptySet(), earned(listOf(round5(249, 1, 0, 0, 0))))
    }

    @Test
    fun cleanHandsNeedThreeRoundsWithoutPoints() {
        assertEquals(emptySet(), earned(listOf(nothing, even, nothing)))
        assertEquals(setOf(Achievement.CLEAN_HANDS), earned(listOf(nothing, even, nothing, nothing)))
    }

    @Test
    fun softTouchNeedsThePapayooThreeTimes() {
        assertEquals(emptySet(), earned(listOf(taken, taken, even)))
        assertEquals(setOf(Achievement.SOFT_TOUCH), earned(listOf(taken, taken, even, taken)))
        assertEquals(emptySet(), earned(listOf(taken, taken, taken), player = PAUL))
    }

    @Test
    fun visionaryNeedsAWonBetOfTwentyOrMore() {
        val variants = PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.Fixed()))

        fun bet(points: Int, announced: Int) =
            earned(listOf(round5(points, 50, 50, 50, 100 - points, bets = mapOf(CAMILLE to announced))), variants)
        assertEquals(setOf(Achievement.VISIONARY), bet(points = 20, announced = 20))
        assertEquals(emptySet(), bet(points = 19, announced = 19))
        assertEquals(emptySet(), bet(points = 20, announced = 30))
    }

    private val revenge = PapayooVariants(revenge = PapayooRevengeVariant())

    /** Camille reçoit le Papayoo de Paul, ou le lui rend. */
    private val received = even.copy(papayooGiver = PAUL, papayooHolder = CAMILLE)
    private val returned = even.copy(papayooGiver = CAMILLE, papayooHolder = PAUL)

    @Test
    fun twoPapayoosAreReturnedAtOnceOrOneByOne() {
        val expected = setOf(Achievement.TIT_FOR_TAT)
        assertEquals(expected, earned(listOf(received, received, returned), revenge))
        assertEquals(expected, earned(listOf(received, returned, received, returned), revenge))
        assertEquals(emptySet(), earned(listOf(received, returned), revenge))
        assertEquals(emptySet(), earned(listOf(received, received, returned), revenge, player = PAUL))
    }

    @Test
    fun roundsTakenFromAnotherGameAreIgnored() {
        assertEquals(emptySet(), earned(listOf(nothing, nothing, nothing), inherited = 1))
        assertEquals(emptySet(), earned(listOf(round5(250, 0, 0, 0, 0), even), inherited = 1))
        assertEquals(setOf(Achievement.SWEEP), earned(listOf(even, round5(250, 0, 0, 0, 0)), inherited = 1))
        assertEquals(emptySet(), earned(listOf(received, returned, received, returned), revenge, inherited = 2))
    }

    @Test
    fun roundsPlayedAfterLeavingAreIgnored() {
        val four = FIVE_PLAYERS - CAMILLE
        val game = PapayooSavedGame(
            id = 1,
            createdAt = 1,
            setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE),
            records = listOf(nothing, nothing, PapayooRoundInput(four.zip(listOf(100, 50, 50, 50)).toMap()))
                .map { PapayooRoundRecord(it, 2000) },
            target = 2000,
            finish = null,
            changes = listOf(PapayooSetupChange(3, PapayooGameSetup(four, PapayooVariants.NONE))),
        )
        // Deux manches sans point, puis une où Camille n'est plus là.
        assertEquals(emptySet(), PapayooAchievements.of(CAMILLE, game))
    }
}
