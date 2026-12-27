package com.leclaude.tableurplus.ui.games

import com.leclaude.tableurplus.domain.model.GameType
import org.junit.Test
import kotlin.test.assertEquals

class PlayableGameTest {
    @Test
    fun `every saved game has its own screens`() {
        assertEquals(GameType.entries, PlayableGame.entries.map { it.type })
        GameType.entries.forEach { assertEquals(it, PlayableGame.of(it).type) }
    }
}
