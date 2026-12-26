package com.leclaude.tableurplus.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PlayerNamesTest {
    @Test
    fun namesAreCleaned() {
        assertEquals("Marie Lou", PlayerNames.clean("  Marie \t Lou "))
        assertEquals("", PlayerNames.clean("   "))
    }

    @Test
    fun caseIsIgnoredEvenWithAccents() {
        assertEquals(PlayerNames.key("Élodie"), PlayerNames.key(" élodie "))
        assertEquals(PlayerNames.key("PAUL"), PlayerNames.key("paul"))
    }

    @Test
    fun accentsMakeDifferentPlayers() = assertNotEquals(PlayerNames.key("Lea"), PlayerNames.key("Léa"))

    @Test
    fun sortingIgnoresCaseAndAccents() {
        val names = listOf("Fanny", "zoé", "Élodie", "Œdipe", "adam")
        assertEquals(listOf("adam", "Élodie", "Fanny", "Œdipe", "zoé"), names.sortedBy(PlayerNames::sortKey))
    }
}
