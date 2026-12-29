package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.testing.assertRefused
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkyjoGameEditingTest {

    private val players = listOf(A, B, C)

    private fun game(settings: SkyjoGameSettings, vararg rounds: SkyjoRoundRecord) =
        SkyjoSavedGame(1, createdAt = 0, SkyjoGameSetup(players, settings), rounds.toList(), finish = null)

    /** Partie après la modification. */
    private fun SkyjoSavedGame.edited(edit: SkyjoGameEdit) =
        copy(changes = SkyjoGameEditing.base(this).changes + listOfNotNull(SkyjoGameEditing.change(edit, this)))

    private val started = game(CLASSIC, round(A to 10, B to 21, C to 60))

    @Test
    fun playedRoundsKeepTheirRules() {
        val withMilestones = SkyjoGameSettings(variants = SkyjoVariants(milestoneBonus = -10))
        val edited = started.edited(SkyjoGameEdit(players, withMilestones))
        val next = edited.copy(records = edited.records + round(A to 1, B to 4, C to 15))
        assertEquals(mapOf(A to 11, B to 15, C to 65), next.progress.totals)
        assertEquals(CLASSIC, next.progress.rounds[0].rules.settings)
        assertEquals(withMilestones, next.progress.rounds[1].rules.settings)
        assertNotNull(next.progress.changeBefore(2))
        assertNull(next.progress.changeBefore(1))
    }

    @Test
    fun arrivingPlayerStartsAtTheAverageAndDepartedPlayersLeaveTheRanking() {
        assertEquals(30, SkyjoGameEditing.defaultArrivalScore(started.progress))
        val edited = started.edited(SkyjoGameEdit(listOf(D, A, B), CLASSIC, mapOf(D to 30))).progress
        assertEquals(mapOf(D to 30, A to 10, B to 21), edited.totals)
        assertEquals(mapOf(C to 60), edited.departed)
        assertEquals(listOf(A, B, C, D), edited.allPlayers)
        assertEquals(listOf(D, A, B), edited.nextRound.players)
    }

    @Test
    fun arrivalScoreTriggersNoCorrection() {
        val house = SkyjoGameSettings(variants = SkyjoVariants(rescue = true, milestoneBonus = -10))
        val edited = started.edited(SkyjoGameEdit(players + D, house, mapOf(D to 50)))
        assertEquals(50, edited.progress.totals[D])
    }

    @Test
    fun averageIgnoresEliminatedPlayers() {
        val survival = game(SURVIVAL_ONLY, round(A to 10, B to 20, C to 101))
        assertEquals(15, SkyjoGameEditing.defaultArrivalScore(survival.progress))
    }

    @Test
    fun aSecondEditReplacesTheFirstAndUndoingItRemovesTheChange() {
        val once = started.edited(SkyjoGameEdit(players, SkyjoGameSettings(SkyjoGameEnd.PointLimit(200))))
        val twice = once.edited(SkyjoGameEdit(players, SkyjoGameSettings(SkyjoGameEnd.PointLimit(150))))
        assertEquals(150, twice.progress.setup.settings.pointLimit)
        assertEquals(1, twice.changes.size)
        assertEquals(emptyList(), twice.edited(SkyjoGameEdit(players, CLASSIC)).changes)
    }

    @Test
    fun structuralErrorsAreReported() {
        fun errors(edit: SkyjoGameEdit) = SkyjoGameEditing.validate(edit, started)
        assertEquals(listOf<SkyjoEditError>(SkyjoEditError.PlayerCount), errors(SkyjoGameEdit(listOf(A), CLASSIC)))
        assertEquals(listOf<SkyjoEditError>(SkyjoEditError.PlayerCount), errors(SkyjoGameEdit(listOf(A, A), CLASSIC)))
        assertEquals(listOf<SkyjoEditError>(SkyjoEditError.Arrivals), errors(SkyjoGameEdit(players + D, CLASSIC)))
        assertEquals(
            listOf<SkyjoEditError>(SkyjoEditError.Arrivals),
            errors(SkyjoGameEdit(players, CLASSIC, mapOf(A to 3))),
        )
        assertRefused("PlayerCount") {
            SkyjoGameEditing.change(SkyjoGameEdit(listOf(A), CLASSIC), started)
        }
    }

    @Test
    fun theLimitMustLetTheGameGoOn() {
        fun errors(end: SkyjoGameEnd, variants: SkyjoVariants = SkyjoVariants()) =
            SkyjoGameEditing.validate(SkyjoGameEdit(players, SkyjoGameSettings(end, variants)), started)
        assertEquals(listOf<SkyjoEditError>(SkyjoEditError.LimitTooLow(70)), errors(SkyjoGameEnd.PointLimit(60)))
        assertEquals(emptyList(), errors(SkyjoGameEnd.PointLimit(70)))
        // Avec Survie, la limite exacte ne fait pas sortir.
        assertEquals(emptyList(), errors(SkyjoGameEnd.PointLimit(60), SkyjoVariants(survival = true)))
        val tooLow = errors(SkyjoGameEnd.PointLimit(50), SkyjoVariants(survival = true))
        assertEquals(listOf<SkyjoEditError>(SkyjoEditError.LimitTooLow(60)), tooLow)
        assertEquals(listOf<SkyjoEditError>(SkyjoEditError.TooFewRounds(2)), errors(SkyjoGameEnd.RoundCount(1)))
        assertEquals(emptyList(), errors(SkyjoGameEnd.RoundCount(2)))
    }

    @Test
    fun raisedLimitBringsBackEliminatedPlayers() {
        val finished = game(SURVIVAL_ONLY, round(A to 10, B to 105, C to 125))
        assertTrue(finished.progress.isOver)
        val tooLow =
            SkyjoGameEditing.validate(SkyjoGameEditing.withEnd(finished, SkyjoGameEnd.PointLimit(100)), finished)
        assertEquals(listOf<SkyjoEditError>(SkyjoEditError.LimitTooLow(110)), tooLow)

        val resumed = finished.edited(SkyjoGameEditing.withEnd(finished, SkyjoGameEnd.PointLimit(110))).progress
        assertFalse(resumed.isOver)
        assertEquals(listOf(A, B), resumed.nextRound.players)
        assertEquals(mapOf(C to 1), resumed.eliminations)
    }

    @Test
    fun anEliminatedPlayerExactlyAtTheNewLimitComesBack() {
        val finished = game(SURVIVAL_ONLY, round(A to 10, B to 110, C to 125))
        val resumed = finished.edited(SkyjoGameEditing.withEnd(finished, SkyjoGameEnd.PointLimit(110))).progress
        assertEquals(listOf(A, B), resumed.nextRound.players)
        assertEquals(mapOf(C to 1), resumed.eliminations)
    }

    @Test
    fun twoToEightPlayersCanGoOn() {
        assertEquals(emptyList(), SkyjoGameEditing.validate(SkyjoGameEdit(listOf(A, B), CLASSIC), started))
        val five = (11L..15L).map(::PlayerId)
        val eight = SkyjoGameEdit(players + five, CLASSIC, five.associateWith { 30 })
        assertEquals(eight.players, started.edited(eight).progress.nextRound.players)
    }

    @Test
    fun aRescueAddedLaterAlsoHalvesATotalThatStaysAtTheLimit() {
        val atLimit = game(SURVIVAL_ONLY, round(B to 1, A to 100, C to 60))
        val withRescue = SURVIVAL_ONLY.copy(variants = SURVIVAL_ONLY.variants.copy(rescue = true))
        val edited = atLimit.edited(SkyjoGameEdit(players, withRescue))
        assertEquals(100, edited.progress.totals[A])
        val next = edited.copy(records = edited.records + round(B to -1, A to 0, C to 5))
        assertEquals(50, next.progress.totals[A])
    }

    @Test
    fun aPlayerBackInTheGameDoesNotTakeTheKitAwayFromItsHolder() {
        val survival = game(SURVIVAL_ONLY, round(C to 1, A to 120, B to 60))
        assertEquals(setOf(B), survival.progress.kitHolders)
        val higher = SURVIVAL_ONLY.copy(end = SkyjoGameEnd.PointLimit(150))
        val edited = survival.edited(SkyjoGameEdit(players, higher)).progress
        assertEquals(players, edited.nextRound.players)
        assertEquals(setOf(B), edited.kitHolders)
    }

    @Test
    fun disablingSurvivalBringsEveryoneBack() {
        val survival = game(SURVIVAL_ONLY, round(A to 10, B to 20, C to 105))
        val edit = SkyjoGameEdit(players, SkyjoGameSettings(SkyjoGameEnd.RoundCount(5)))
        assertEquals(players, survival.edited(edit).progress.nextRound.players)
    }

    @Test
    fun aDepartingPlayerLosesTheKit() {
        val survival = game(SURVIVAL_ONLY, round(A to 10, B to 20, C to 30))
        assertEquals(setOf(C), survival.progress.kitHolders)
        assertEquals(setOf(C), survival.edited(SkyjoGameEdit(listOf(C, A, B), SURVIVAL_ONLY)).progress.kitHolders)
        assertEquals(emptySet(), survival.edited(SkyjoGameEdit(listOf(A, B), SURVIVAL_ONLY)).progress.kitHolders)
        assertEquals(emptySet(), survival.edited(SkyjoGameEdit(players, CLASSIC)).progress.kitHolders)
    }

    @Test
    fun resumingKeepsAPendingArrival() {
        val edited = started.edited(SkyjoGameEdit(players + D, CLASSIC, mapOf(D to 30)))
        val resumed = edited.edited(SkyjoGameEditing.withEnd(edited, SkyjoGameEnd.PointLimit(150)))
        assertEquals(30, resumed.progress.totals[D])
        assertEquals(150, resumed.progress.setup.settings.pointLimit)
        assertEquals(70, SkyjoGameEditing.minimumLimit(SkyjoGameEdit(players, CLASSIC), started))
    }

    @Test
    fun changesAreCheckedByTheEngine() {
        val setup = SkyjoGameSetup(players, CLASSIC)
        assertRefused("numérotées à partir de 1") { SkyjoSetupChange(0, setup) }
        assertRefused("après la prochaine manche") {
            SkyjoGameEngine.progress(setup, emptyList(), listOf(SkyjoSetupChange(2, setup)))
        }
        val twice = listOf(SkyjoSetupChange(1, setup), SkyjoSetupChange(1, setup))
        assertRefused("avant la même manche") { SkyjoGameEngine.progress(setup, emptyList(), twice) }
        val noScore = listOf(SkyjoSetupChange(1, SkyjoGameSetup(players + D, CLASSIC)))
        assertRefused("Score d'arrivée") { SkyjoGameEngine.progress(setup, emptyList(), noScore) }
    }

    @Test
    fun anEditKeepsTheChangesOfPlayedRounds() {
        val once = started.edited(SkyjoGameEdit(players + D, CLASSIC, mapOf(D to 30)))
        val played = once.copy(records = once.records + round(A to 1, B to 2, C to 3, D to 4))
        assertEquals(played, SkyjoGameEditing.base(played))

        val twice = played.edited(SkyjoGameEditing.withEnd(played, SkyjoGameEnd.PointLimit(150)))
        assertEquals(listOf(2, 3), twice.changes.map { it.beforeRound })
        // L'arrivée de D appartient à la manche 2 : elle n'est pas redemandée.
        assertEquals(emptyMap(), twice.changes.last().arrivals)
        assertEquals(mapOf(A to 11, B to 23, C to 63, D to 34), twice.progress.totals)
    }

    @Test
    fun noMoreThanEightPlayers() {
        val arrivals = (4L..9L).map(::PlayerId)
        val edit = SkyjoGameEdit(players + arrivals, CLASSIC, arrivals.associateWith { 30 })
        assertEquals(listOf<SkyjoEditError>(SkyjoEditError.PlayerCount), SkyjoGameEditing.validate(edit, started))
    }

    @Test
    fun anEliminatedPlayerCanLeave() {
        val survival = game(SURVIVAL_ONLY, round(A to 10, B to 20, C to 105))
        val edited = survival.edited(SkyjoGameEdit(listOf(A, B), SURVIVAL_ONLY)).progress
        assertEquals(emptyMap(), edited.eliminations)
        assertEquals(mapOf(C to 105), edited.departed)
        assertEquals(listOf(A, B), edited.nextRound.players)
    }

    /** Survie prévue pour la manche 2, puis total de C corrigé à la manche 1, jouée sans Survie. */
    private fun survivalPlannedThenCorrected(total: Int): SkyjoSavedGame =
        started.edited(SkyjoGameEdit(players, SURVIVAL_ONLY)).copy(records = listOf(round(A to 10, B to 5, C to total)))

    @Test
    fun aCorrectionBeyondTheLimitEndsTheGameBeforeSurvivalStarts() {
        // À la limite exacte, C reste en jeu.
        listOf(99, 100).forEach { assertFalse(survivalPlannedThenCorrected(it).progress.isOver, "Total $it") }
        val over = survivalPlannedThenCorrected(101)
        assertTrue(over.progress.isOver)
        val finish = SkyjoGameLifecycle.finishAfterChange(over.progress, current = null, now = 7)
        assertEquals(SkyjoFinishState(at = 7, manual = false), finish)
        // Personne n'a été éliminé : le classement suit les totaux.
        assertEquals(emptyMap(), over.progress.eliminations)
        assertEquals(listOf(B, A, C), over.progress.ranking.map { it.player })
    }

    @Test
    fun aGameEndedBeforeSurvivalResumesWithAHigherLimit() {
        val over = survivalPlannedThenCorrected(101)
        val end = SkyjoGameEnd.PointLimit(110)
        assertEquals(110, SkyjoGameEditing.minimumLimit(SkyjoGameEditing.withEnd(over, end), over))
        val resumed = over.edited(SkyjoGameEditing.withEnd(over, end)).progress
        assertFalse(resumed.isOver)
        assertEquals(players, resumed.nextRound.players)
        assertTrue(resumed.setup.settings.survivalActive)
    }

    @Test
    fun aLowerLimitPlannedWithSurvivalFollowsTheSameRule() {
        fun corrected(total: Int): SkyjoGameProgress {
            val lower = SURVIVAL_ONLY.copy(end = SkyjoGameEnd.PointLimit(80))
            val planned = game(SURVIVAL_ONLY, round(A to 10, B to 21, C to 60)).edited(SkyjoGameEdit(players, lower))
            return planned.copy(records = listOf(round(A to 10, B to 5, C to total))).progress
        }
        assertFalse(corrected(80).isOver)
        assertTrue(corrected(81).isOver)
    }

    @Test
    fun aPlayerEliminatedBySurvivalDoesNotEndTheGame() {
        val survival = game(SURVIVAL_ONLY, round(A to 10, B to 20, C to 101))
        assertEquals(setOf(C), survival.progress.eliminations.keys)
        assertFalse(survival.progress.isOver)
    }
}
