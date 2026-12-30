package com.leclaude.tableurplus.feature.counter.game

import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.CounterGames.round
import kotlinx.coroutines.flow.map
import org.junit.Test
import kotlin.collections.Map
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CounterEndRequestTest {

    private fun request(end: CounterEnd, vararg rounds: Map<PlayerId, Int>) = CounterEndRequest.of(
        CounterGames.game(*rounds, counter = CounterGames.belote.copy(end = end)),
        CounterEndAction.RESUME,
    )

    private fun CounterEndRequest.values() = choices.map { it.end to it.step }

    @Test
    fun `a game that can go on needs no new end`() {
        assertNull(request(CounterEnd.Target(1000), round(999, 0, 0)))
        assertNull(request(CounterEnd.RoundCount(2), round(1, 2, 3)))
        assertNull(request(CounterEnd.Manual, round(1, 2, 3)))
    }

    @Test
    fun `example 7, the new target is above every total, or the game ends by hand`() {
        val request = assertNotNull(request(CounterEnd.Target(1000), round(950, 980, 400), round(60, 60, 100)))
        assertEquals(1041, request.minimum)
        assertEquals(
            listOf(CounterEnd.Target(1100) to 100, CounterEnd.Target(1250) to 250, CounterEnd.Target(1500) to 500) +
                (CounterEnd.Manual to 0),
            request.values(),
        )
        assertNull(request.parse("1040"))
        assertEquals(CounterEnd.Target(1041), request.parse("1041"))
        assertNull(request.parse(""))
    }

    @Test
    fun `targets that would end the game at once are not offered`() {
        val request = assertNotNull(request(CounterEnd.Target(100), round(125, 0, 0)))
        assertEquals(listOf(CounterEnd.Target(150) to 50, CounterEnd.Manual to 0), request.values())
        val huge = assertNotNull(request(CounterEnd.Target(99_999), *Array(11) { round(9_999, 0, 0) }))
        assertEquals(listOf<Pair<CounterEnd, Int>>(CounterEnd.Manual to 0), huge.values())
        val tiny = assertNotNull(request(CounterEnd.Target(1), round(1, 0, 0)))
        assertEquals(listOf(CounterEnd.Target(2) to 1, CounterEnd.Manual to 0), tiny.values())
    }

    @Test
    fun `reached rounds ask for more of them`() {
        val request = assertNotNull(request(CounterEnd.RoundCount(2), round(1, 2, 3), round(1, 2, 3)))
        assertEquals(
            listOf(CounterEnd.RoundCount(3) to 1, CounterEnd.RoundCount(5) to 3, CounterEnd.RoundCount(7) to 5) +
                (CounterEnd.Manual to 0),
            request.values(),
        )
        assertNull(request.parse("2"))
        assertEquals(CounterEnd.RoundCount(3), request.parse("3"))
        val last = assertNotNull(request(CounterEnd.RoundCount(98), *Array(98) { round(1, 2, 3) }))
        assertEquals(listOf(CounterEnd.RoundCount(99) to 1, CounterEnd.Manual to 0), last.values())
    }
}
