package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import kotlin.test.Test
import kotlin.test.assertEquals

class PapayooMissingPointsTest {

    private val players = listOf(PlayerId(1), PlayerId(2), PlayerId(3))

    private fun entered(vararg points: Int) = players.zip(points.toList()).toMap()

    @Test
    fun `remaining goes from 250 down to 0`() {
        assertEquals(250, PapayooMissingPoints.remaining(emptyMap()))
        assertEquals(177, PapayooMissingPoints.remaining(entered(15, 58)))
        assertEquals(0, PapayooMissingPoints.remaining(entered(100, 90, 60)))
        assertEquals(-12, PapayooMissingPoints.remaining(entered(200, 62)))
    }

    @Test
    fun `the last missing player gets the rest`() {
        assertEquals(mapOf(players[2] to 60), PapayooMissingPoints.suggest(entered(100, 90), players))
        assertEquals(mapOf(players[2] to 0), PapayooMissingPoints.suggest(entered(100, 150), players))
    }

    @Test
    fun `everyone left gets 0 once 250 is reached`() {
        assertEquals(mapOf(players[1] to 0, players[2] to 0), PapayooMissingPoints.suggest(entered(250), players))
    }

    @Test
    fun `nothing is suggested when it cannot be deduced`() {
        assertEquals(emptyMap(), PapayooMissingPoints.suggest(emptyMap(), players))
        assertEquals(emptyMap(), PapayooMissingPoints.suggest(entered(100), players))
        assertEquals(emptyMap(), PapayooMissingPoints.suggest(entered(200, 62), players))
        assertEquals(emptyMap(), PapayooMissingPoints.suggest(entered(100, 90, 60), players))
    }
}
