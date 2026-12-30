package com.leclaude.tableurplus.domain.counter.model

import com.leclaude.tableurplus.domain.model.GameType
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CounterNamesTest {

    @Test
    fun theOtherGamesKeepTheirNames() {
        (GameType.entries - GameType.COUNTER).forEach { assertTrue(CounterNames.isReserved(it.code), it.code) }
        assertTrue(CounterNames.isReserved("  SKYJO "))
        assertFalse(CounterNames.isReserved("Skyjo à deux"))
        assertFalse(CounterNames.isReserved("Belote"))
    }
}
