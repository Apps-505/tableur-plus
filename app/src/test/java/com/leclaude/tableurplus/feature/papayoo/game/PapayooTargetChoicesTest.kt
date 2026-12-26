package com.leclaude.tableurplus.feature.papayoo.game

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PapayooTargetChoicesTest {
    @Test
    fun `choices start from the current target and skip values under the minimum`() {
        val request =
            PapayooTargetRequest(gameId = 2, action = TargetAction.RESUME, currentTarget = 200, minimumTarget = 211)
        assertEquals(listOf(false, true, true, true), TargetChoices.of(request).map { it.valid })
        assertEquals(listOf(200, 250, 300, 450), TargetChoices.of(request).map { it.target })
        assertEquals(250, TargetChoices.default(request))
        assertEquals(211, TargetChoices.parse("211", request))
        assertNull(TargetChoices.parse("210", request))
        assertNull(TargetChoices.parse("", request))
    }
}
