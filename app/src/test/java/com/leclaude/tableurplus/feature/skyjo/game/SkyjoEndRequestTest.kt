package com.leclaude.tableurplus.feature.skyjo.game

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.SkyjoGames.round
import kotlinx.coroutines.flow.map
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SkyjoEndRequestTest {

    private val classic = SkyjoGameMode.CLASSIC.settings

    private fun request(settings: SkyjoGameSettings, vararg rounds: SkyjoRoundInput) =
        SkyjoEndRequest.of(SkyjoGames.game(settings, *rounds, playerCount = 3), SkyjoEndAction.RESUME)

    @Test
    fun `a game that can go on needs no new end`() {
        assertNull(request(classic, round(10, 20, 30)))
        assertNull(request(classic.copy(end = SkyjoGameEnd.RoundCount(2)), round(10, 20, 30)))
    }

    @Test
    fun `a reached limit asks for a higher one, above every total`() {
        val request = assertNotNull(request(classic, round(10, 80, 90), round(10, 20, 70)))
        val limits = assertNotNull(request.limits)
        assertNull(request.rounds)
        assertEquals(170, limits.minimum)
        assertEquals(listOf(150 to false, 200 to true, 250 to true), limits.choices.map { it.value to it.valid })
        assertEquals(200, limits.default)
        assertEquals(SkyjoGameEnd.PointLimit(170), request.newEnd(170, null))
        assertNull(request.newEnd(null, null))
    }

    @Test
    fun `a survival game may restart with a total equal to the limit`() {
        val request = assertNotNull(request(SkyjoGameMode.SURVIVAL.settings, round(10, 120, 143 - 13)))
        assertEquals(120, request.limits?.minimum)
    }

    @Test
    fun `reached rounds ask for one, three, five or more rounds`() {
        val rounds = arrayOf(round(10, 20, 30), round(10, 20, 30))
        val byRounds = assertNotNull(request(classic.copy(end = SkyjoGameEnd.RoundCount(2)), *rounds))
        assertEquals(listOf(3, 5, 7), byRounds.rounds?.choices?.map { it.value })
        assertEquals(SkyjoGameEnd.RoundCount(5), byRounds.newEnd(null, 5))

        val capped = assertNotNull(request(classic.copy(end = SkyjoGameEnd.PointLimit(100, maxRounds = 2)), *rounds))
        assertNull(capped.limits)
        assertEquals(SkyjoGameEnd.PointLimit(100, maxRounds = 3), capped.newEnd(null, 3))
    }

    @Test
    fun `both ends can be asked at once`() {
        val both = classic.copy(end = SkyjoGameEnd.PointLimit(100, maxRounds = 1))
        val request = assertNotNull(request(both, round(10, 20, 110)))
        assertNull(request.newEnd(150, null))
        assertEquals(SkyjoGameEnd.PointLimit(150, maxRounds = 2), request.newEnd(150, 2))
    }
}
