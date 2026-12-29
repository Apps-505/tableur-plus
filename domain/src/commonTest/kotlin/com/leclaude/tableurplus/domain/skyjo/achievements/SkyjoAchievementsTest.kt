package com.leclaude.tableurplus.domain.skyjo.achievements

import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.skyjo.rules.A
import com.leclaude.tableurplus.domain.skyjo.rules.B
import com.leclaude.tableurplus.domain.skyjo.rules.C
import com.leclaude.tableurplus.domain.skyjo.rules.CLASSIC
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange
import com.leclaude.tableurplus.domain.skyjo.rules.round
import kotlin.test.Test
import kotlin.test.assertEquals

class SkyjoAchievementsTest {

    private fun game(
        vararg rounds: SkyjoRoundRecord,
        settings: SkyjoGameSettings = CLASSIC,
        changes: List<SkyjoSetupChange> = emptyList(),
    ) = SkyjoSavedGame(
        id = 1,
        createdAt = 1,
        setup = SkyjoGameSetup(listOf(A, B, C), settings),
        records = rounds.toList(),
        finish = null,
        changes = changes,
    )

    private fun earned(vararg rounds: SkyjoRoundRecord, settings: SkyjoGameSettings = CLASSIC, player: PlayerId = A) =
        SkyjoAchievements.of(player, game(*rounds, settings = settings))

    private fun SkyjoRoundRecord.copied() = copy(inherited = true)

    private val closed = round(A to 5, B to 20, C to 30)

    @Test
    fun coldBloodReadsTheCardsNotTheScoreAfterTheBonus() {
        assertEquals(setOf(Achievement.COLD_BLOOD), earned(round(B to 5, A to -1, C to 30)))
        assertEquals(emptySet(), earned(round(B to 5, A to 0, C to 30)))
        // Coup double : 2 − 2 ou moins, avec des cartes au-dessus de zéro.
        val bonus = SkyjoGameSettings(variants = SkyjoVariants(closingBonus = true))
        assertEquals(emptySet(), earned(round(A to 2, B to 20, C to 30), settings = bonus))
    }

    @Test
    fun aDoubleLockNeedsTwoSuccessfulClosings() {
        val missed = round(A to 5, B to 4, C to 30)
        assertEquals(emptySet(), earned(closed, missed))
        assertEquals(setOf(Achievement.DOUBLE_LOCK), earned(closed, missed, closed))
        assertEquals(emptySet(), earned(closed, closed, player = B))
    }

    @Test
    fun anAnalystMissesAClosingForFortyPointsOrMore() {
        assertEquals(setOf(Achievement.ANALYST), earned(round(A to 20, B to 4, C to 30)))
        assertEquals(emptySet(), earned(round(A to 19, B to 4, C to 30)))
        assertEquals(emptySet(), earned(round(B to 4, A to 40, C to 30)))
    }

    @Test
    fun aSniperStopsRightOnTheLimit() {
        val rescue = SkyjoGameSettings(variants = SkyjoVariants(rescue = true))
        val onTheLimit = round(B to 4, A to 100, C to 30)
        assertEquals(setOf(Achievement.SNIPER), earned(onTheLimit, settings = rescue))
        assertEquals(emptySet(), earned(onTheLimit))
        // Un palier n'est pas un sauvetage.
        val milestones = SkyjoGameSettings(variants = SkyjoVariants(rescue = true, milestoneBonus = -10))
        assertEquals(emptySet(), earned(round(B to 4, A to 25, C to 30), settings = milestones))
    }

    @Test
    fun roundsTakenFromAnotherGameAreIgnored() {
        assertEquals(emptySet(), earned(closed.copied(), closed))
        assertEquals(emptySet(), earned(round(B to 5, A to -1, C to 30).copied()))
        assertEquals(setOf(Achievement.DOUBLE_LOCK), earned(closed.copied(), closed, closed))
    }

    private val survival = SkyjoGameSettings(SkyjoGameEnd.PointLimit(100), SkyjoVariants(survival = true))

    @Test
    fun eliminatedPlayersAreBehindTheOthers() {
        // B sort avec 101, puis A avec 105 : sorti plus tard, A reste devant malgré un total plus haut.
        val course = SkyjoAchievements.course(
            game(round(C to 10, A to 60, B to 101), round(C to 10, A to 45), settings = survival),
        )
        assertEquals(mapOf(C to 1, A to 2, B to 3), course.rounds[0].places)
        assertEquals(mapOf(C to 1, A to 2, B to 3), course.rounds[1].places)
        assertEquals(listOf(A, C), course.rounds[1].played)
        assertEquals(mapOf(A to 105, B to 101, C to 20), course.totals)
    }

    @Test
    fun aPlayerBackInTheGameIsRankedByScoreAgain() {
        val change = SkyjoSetupChange(2, SkyjoGameSetup(listOf(A, B, C), CLASSIC))
        val course = SkyjoAchievements.course(
            game(
                round(C to 10, A to 60, B to 101),
                round(B to 1, A to 50, C to 10),
                settings = survival,
                changes = listOf(change),
            ),
        )
        assertEquals(mapOf(C to 1, B to 2, A to 3), course.rounds[1].places)
    }
}
