package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.data.repository.PlayerNameError
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class PlayerRepositoryTest {

    private lateinit var database: TableurPlusDatabase
    private lateinit var repository: DefaultPlayerRepository

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        repository = DefaultPlayerRepository(database.playerDao(), FakeTimeSource())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun playersAreSortedIgnoringCase() = runTest {
        repository.addPlayer("paul")
        repository.addPlayer("  Camille ")
        repository.addPlayer("Élodie")
        assertEquals(listOf("Camille", "Élodie", "paul"), repository.observePlayers().first().map { it.name })
    }

    @Test
    fun blankAndDuplicateNamesAreRefused() = runTest {
        assertTrue(repository.addPlayer("Julie").isSuccess)
        assertIs<PlayerNameError.Blank>(repository.addPlayer("   ").exceptionOrNull())
        assertIs<PlayerNameError.AlreadyUsed>(repository.addPlayer("JULIE").exceptionOrNull())
        assertEquals(1, repository.observePlayers().first().size)
    }

    @Test
    fun newPlayersGetDistinctRandomIconsUnlessOneIsChosen() = runTest {
        val first = repository.addPlayer("Julie").getOrThrow()
        val second = repository.addPlayer("Paul").getOrThrow()
        assertNotNull(PlayerIcons.find(first.icon))
        assertNotEquals(first.icon, second.icon)
        assertEquals("fox", repository.addPlayer("Léa", icon = "fox").getOrThrow().icon)
        // Icône inconnue (catalogue plus récent) : tirée au hasard.
        assertNotNull(PlayerIcons.find(repository.addPlayer("Sam", icon = "inconnue").getOrThrow().icon))
    }

    @Test
    fun iconsCanBeChanged() = runTest {
        val julie = repository.addPlayer("Julie").getOrThrow()
        repository.setIcon(julie.id, "octopus")
        assertEquals("octopus", repository.observePlayers().first().single().icon)
    }

    @Test
    fun accentedCapitalsAreTheSameName() = runTest {
        assertTrue(repository.addPlayer("Élodie").isSuccess)
        assertIs<PlayerNameError.AlreadyUsed>(repository.addPlayer("élodie").exceptionOrNull())
        assertTrue(repository.addPlayer("Elodie").isSuccess)
    }

    @Test
    fun playersCanBeRenamed() = runTest {
        val julie = repository.addPlayer("julie").getOrThrow()
        repository.addPlayer("Paul")
        // Son propre nom, avec une majuscule : accepté.
        assertTrue(repository.renamePlayer(julie.id, " Julie ").isSuccess)
        assertIs<PlayerNameError.AlreadyUsed>(repository.renamePlayer(julie.id, "PAUL").exceptionOrNull())
        assertIs<PlayerNameError.Blank>(repository.renamePlayer(julie.id, " ").exceptionOrNull())
        assertEquals(listOf("Julie", "Paul"), repository.observePlayers().first().map { it.name })
        // L'ancien nom redevient libre.
        assertTrue(repository.renamePlayer(julie.id, "Julia").isSuccess)
        assertTrue(repository.addPlayer("Julie").isSuccess)
    }
}
