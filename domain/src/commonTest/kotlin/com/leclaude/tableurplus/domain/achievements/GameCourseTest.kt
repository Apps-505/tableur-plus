package com.leclaude.tableurplus.domain.achievements

import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayerId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameCourseTest {
    private val ids = (1L..6L).map(::PlayerId)
    private val me = ids[0]

    /** Places dans l'ordre des joueurs, la mienne d'abord. */
    private fun standing(vararg places: Int, inherited: Boolean = false) =
        RoundStanding(ids.take(places.size), ids.zip(places.toList()).toMap(), inherited)

    private fun course(vararg rounds: RoundStanding) = GameCourse(rounds.toList(), emptyMap())

    @Test
    fun lastPlaceCanBeSharedButNotByEveryone() {
        fun last(vararg places: Int) = GameCourse.isLast(me, standing(*places).places)
        assertTrue(last(3, 1, 2))
        assertTrue(last(2, 1, 2))
        assertFalse(last(2, 1, 3))
        assertFalse(last(1, 1, 1))
        assertFalse(GameCourse.isLast(PlayerId(9), standing(1, 2).places))
    }

    @Test
    fun theHalfIsReadAfterTheFirstHalfOfTheRounds() {
        val last = standing(3, 1, 2)
        val first = standing(1, 2, 3)
        assertTrue(course(first, last, first, first).wasLastHalfway(me))
        assertFalse(course(last, first, last, first).wasLastHalfway(me))
        // Cinq manches : la moitié est après la deuxième.
        assertTrue(course(first, last, first, first, first).wasLastHalfway(me))
        assertTrue(course(first, first, last, first, first, first).wasLastHalfway(me))
    }

    @Test
    fun aGameOfThreeRoundsHasNoHalf() {
        val last = standing(3, 1, 2)
        assertFalse(course(last, last, last).wasLastHalfway(me))
    }

    @Test
    fun fallingTakesFourPlacesInOneRound() {
        assertTrue(course(standing(1, 2, 3, 4, 5), standing(5, 1, 2, 3, 4)).hasFallen(me))
        assertFalse(course(standing(1, 2, 3, 4, 5), standing(4, 1, 2, 3, 5)).hasFallen(me))
        // Quatre places perdues, mais en deux manches.
        assertFalse(
            course(standing(1, 2, 3, 4, 5), standing(3, 1, 2, 4, 5), standing(5, 1, 2, 3, 4)).hasFallen(me),
        )
        // À égalité avec tous, puis dernier : quatre places perdues.
        assertTrue(course(standing(1, 1, 1, 1, 1), standing(5, 1, 2, 3, 4)).hasFallen(me))
        // Aucun classement avant la première manche.
        assertFalse(course(standing(5, 1, 2, 3, 4)).hasFallen(me))
    }

    @Test
    fun aFallInARoundTakenFromAnotherGameIsIgnored() {
        val before = standing(1, 2, 3, 4, 5, inherited = true)
        assertFalse(course(before, standing(5, 1, 2, 3, 4, inherited = true)).hasFallen(me))
        assertTrue(course(before, standing(5, 1, 2, 3, 4)).hasFallen(me))
    }

    @Test
    fun arrivalsAndMissedRoundsDoNotMakeAnyoneFall() {
        // Quatre joueurs arrivent devant.
        assertFalse(course(standing(1, 2), standing(6, 1, 2, 3, 4, 5)).hasFallen(me))
        val after = standing(5, 1, 2, 3, 4)
        assertFalse(course(standing(1, 2, 3, 4, 5), after.copy(played = ids.drop(1))).hasFallen(me))
        // Arrivé à cette manche : pas de place avant.
        val without = standing(1, 2, 3, 4, 5).let { it.copy(places = it.places - me) }
        assertFalse(course(without, after).hasFallen(me))
    }

    @Test
    fun everyGameButTheCountersHasItsOwnAchievements() {
        val byGame = Achievement.entries.groupingBy { it.game }.eachCount()
        assertEquals(GameType.entries.toSet() - GameType.COUNTER, byGame.keys.filterNotNull().toSet())
        Achievement.entries.forEach { assertEquals(it.steps.sorted(), it.steps) }
    }
}
