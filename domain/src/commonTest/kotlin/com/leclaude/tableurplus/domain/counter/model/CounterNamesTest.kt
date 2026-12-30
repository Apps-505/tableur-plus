package com.leclaude.tableurplus.domain.counter.model

import com.leclaude.tableurplus.domain.model.GameType
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CounterNamesTest {

    @Test
    fun theOtherGamesKeepTheirNames() {
        (GameType.entries - GameType.COUNTER).map { it.code.replace('_', ' ') }
            .forEach { assertTrue(CounterNames.isReserved(it), it) }
        assertTrue(CounterNames.isReserved("  SKYJO "))
        assertFalse(CounterNames.isReserved("Skyjo à deux"))
        assertFalse(CounterNames.isReserved("Belote"))
    }

    @Test
    fun aCounterOlderThanAGameMayHaveItsName() {
        assertTrue(CounterNames.canExist("Skull King"))
        assertTrue(CounterNames.canExist("Belote"))
        assertFalse(CounterNames.canExist("skyjo"))
        assertFalse(CounterNames.canExist("Papayoo"))
    }
}
