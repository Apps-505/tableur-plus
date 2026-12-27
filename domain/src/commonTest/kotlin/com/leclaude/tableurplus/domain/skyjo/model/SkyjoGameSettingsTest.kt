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
        assertEquals(SkyjoVariants(), SkyjoGameMode.CLASSIC.settings.variants)
        SkyjoGameMode.entries.forEach { mode ->
            assertEquals(100, mode.settings.pointLimit)
            assertFalse(mode.settings.variants.doubleDiscard || mode.settings.variants.meFirst)
            assertFalse(mode.settings.variants.gamblerOnLastTurn)
        }
        val house = SkyjoGameMode.SKYJOBAR.settings.variants
        assertFalse(house.survival)
        assertEquals(-10, house.milestoneBonus)
        assertTrue(house.closingBonus && house.rescue && house.rescueKit)
        assertTrue(house.identicalRow && house.straight && house.gambler)
        assertEquals(house.copy(survival = true), SkyjoGameMode.SURVIVAL.settings.variants)
        assertEquals(15, SkyjoGameMode.SURVIVAL.settings.end.maxRounds)
    }

    @Test
    fun theModeIsRecognizedUntilASettingChanges() {
        SkyjoGameMode.entries.forEach { assertEquals(it, SkyjoGameMode.of(it.settings)) }
        val house = SkyjoGameMode.SKYJOBAR.settings
        assertNull(SkyjoGameMode.of(house.copy(variants = house.variants.copy(milestoneBonus = -15))))
        assertNull(SkyjoGameMode.of(house.copy(variants = house.variants.copy(gamblerOnLastTurn = true))))
        assertNull(SkyjoGameMode.of(SkyjoGameSettings(SkyjoGameEnd.PointLimit(150))))
        // Sans Gambler, son option ne change rien au jeu.
        assertEquals(
            SkyjoGameMode.CLASSIC,
            SkyjoGameMode.of(SkyjoGameSettings(variants = SkyjoVariants(gamblerOnLastTurn = true))),
        )
    }

    @Test
    fun invalidSettingsAreRefused() {
        assertFailsWith<IllegalArgumentException> { SkyjoGameEnd.PointLimit(125) }
        assertFailsWith<IllegalArgumentException> { SkyjoGameEnd.PointLimit(maxRounds = 0) }
        assertFailsWith<IllegalArgumentException> { SkyjoGameEnd.RoundCount(0) }
        assertFailsWith<IllegalArgumentException> { SkyjoVariants(milestoneBonus = -7) }
        assertFailsWith<IllegalArgumentException> { SkyjoVariants(milestoneBonus = -30) }
    }

    @Test
    fun impossibleScoresAreDetected() {
        assertTrue(SkyjoGameLimits.isPossibleScore(-17))
        assertTrue(SkyjoGameLimits.isPossibleScore(142))
        assertFalse(SkyjoGameLimits.isPossibleScore(-18))
        assertFalse(SkyjoGameLimits.isPossibleScore(143))
    }
}
