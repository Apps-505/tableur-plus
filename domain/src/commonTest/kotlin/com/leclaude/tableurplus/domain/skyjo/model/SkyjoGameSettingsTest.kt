package com.leclaude.tableurplus.domain.skyjo.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkyjoGameSettingsTest {

    @Test
    fun modesMatchTheRules() {
        assertEquals(Variants(), GameMode.CLASSIC.settings.variants)
        GameMode.entries.forEach { mode ->
            assertEquals(100, mode.settings.pointLimit)
            assertFalse(mode.settings.variants.doubleDiscard)
            assertFalse(mode.settings.variants.gamblerOnLastTurn)
        }
        val house = GameMode.SKYJOBAR.settings.variants
        assertFalse(house.survival)
        assertEquals(-10, house.milestoneBonus)
        assertTrue(house.closingBonus && house.rescue && house.rescueKit)
        assertTrue(house.identicalRow && house.straight && house.gambler)
        assertEquals(house.copy(survival = true), GameMode.SURVIVAL.settings.variants)
        assertEquals(15, GameMode.SURVIVAL.settings.end.maxRounds)
    }

    @Test
    fun theModeIsRecognizedUntilASettingChanges() {
        GameMode.entries.forEach { assertEquals(it, GameMode.of(it.settings)) }
        val house = GameMode.SKYJOBAR.settings
        assertNull(GameMode.of(house.copy(variants = house.variants.copy(milestoneBonus = -15))))
        assertNull(GameMode.of(house.copy(variants = house.variants.copy(gamblerOnLastTurn = true))))
        assertNull(GameMode.of(SkyjoGameSettings(GameEnd.PointLimit(150))))
        // Sans Gambler, son option ne change rien au jeu.
        assertEquals(GameMode.CLASSIC, GameMode.of(SkyjoGameSettings(variants = Variants(gamblerOnLastTurn = true))))
    }

    @Test
    fun invalidSettingsAreRefused() {
        assertFailsWith<IllegalArgumentException> { GameEnd.PointLimit(125) }
        assertFailsWith<IllegalArgumentException> { GameEnd.PointLimit(maxRounds = 0) }
        assertFailsWith<IllegalArgumentException> { GameEnd.RoundCount(0) }
        assertFailsWith<IllegalArgumentException> { Variants(milestoneBonus = -7) }
        assertFailsWith<IllegalArgumentException> { Variants(milestoneBonus = -30) }
    }

    @Test
    fun impossibleScoresAreDetected() {
        assertTrue(SkyjoGameLimits.isPossibleScore(-17))
        assertTrue(SkyjoGameLimits.isPossibleScore(142))
        assertFalse(SkyjoGameLimits.isPossibleScore(-18))
        assertFalse(SkyjoGameLimits.isPossibleScore(143))
    }
}
