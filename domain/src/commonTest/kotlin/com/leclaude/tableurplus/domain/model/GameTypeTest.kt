package com.leclaude.tableurplus.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameTypeTest {
    /** Codes enregistrés chez les utilisateurs : un échec ici signale une rupture avec les données existantes. */
    @Test
    fun codesNeverChange() =
        assertEquals(listOf("papayoo", "skyjo", "counter", "skull_king"), GameType.entries.map { it.code })

    @Test
    fun codesAreReadBack() {
        GameType.entries.forEach { assertEquals(it, GameType.fromCode(it.code)) }
        assertNull(GameType.fromCode("belote"))
    }
}
