package com.leclaude.tableurplus.ui.games

import com.leclaude.tableurplus.domain.model.GameType
import org.junit.Test
import kotlin.test.assertEquals

class PlayableGameTest {
    @Test
    fun `every saved game has its own screens`() {
        // Ordre à l'écran : les compteurs restent en dernier. Celui de `GameType` est enregistré, il ne change pas.
        val shown = listOf(GameType.PAPAYOO, GameType.SKYJO, GameType.SKULL_KING, GameType.COUNTER)
        assertEquals(shown, PlayableGame.entries.map { it.type })
        assertEquals(GameType.entries.toSet(), shown.toSet())
        GameType.entries.forEach { assertEquals(it, PlayableGame.of(it).type) }
    }
}
