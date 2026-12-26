package com.leclaude.tableurplus.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PlayerTest {
    /** Les parties référencent l'identifiant : un joueur renommé garde le sien. */
    @Test
    fun renamingKeepsTheIdentity() {
        val julie = Player(PlayerId(1), "Julie", "fox")
        val renamed = julie.copy(name = "Julia")
        assertEquals(julie.id, renamed.id)
        assertEquals("fox", renamed.icon)
        assertNotEquals(julie, renamed)
    }
}
