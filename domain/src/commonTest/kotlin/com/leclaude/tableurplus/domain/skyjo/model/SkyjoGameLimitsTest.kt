package com.leclaude.tableurplus.domain.skyjo.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SkyjoGameLimitsTest {

    /** Paquet de 150 cartes : 5 « −2 », 15 « 0 », 10 de chacune des autres valeurs. */
    private val deck = (-2..12).flatMap { value ->
        val copies = when (value) {
            -2 -> 5
            0 -> 15
            else -> 10
        }
        List(copies) { value }
    }

    @Test
    fun roundScoreBoundsMatchTheDeck() {
        assertEquals(150, deck.size)
        assertEquals(SkyjoGameLimits.ROUND_SCORE.first, deck.sorted().take(12).sum())
        assertEquals(SkyjoGameLimits.ROUND_SCORE.last, deck.sortedDescending().take(12).sum())
    }

    @Test
    fun pointLimitIsAPositiveMultipleOfTen() {
        assertTrue(SkyjoGameLimits.isValidPointLimit(SkyjoGameLimits.DEFAULT_POINT_LIMIT))
        assertTrue(SkyjoGameLimits.isValidPointLimit(150))
        assertFalse(SkyjoGameLimits.isValidPointLimit(125))
        assertFalse(SkyjoGameLimits.isValidPointLimit(0))
        assertFalse(SkyjoGameLimits.isValidPointLimit(-10))
    }

    @Test
    fun twoToEightPlayers() {
        assertEquals(2..8, SkyjoGameLimits.PLAYERS)
    }
}
