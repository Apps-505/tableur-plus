package com.leclaude.tableurplus.project

import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.testing.codeName
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Ce que chaque jeu doit avoir hors du code de l'appli : contrôles et tests (docs/AJOUTER.md, « Un jeu »). */
class GameFilesTest {

    /** Dossiers des jeux, tels que le contrôle du découpage les attend. */
    private val folders = GameType.entries.joinToString(" ") { it.codeName.lowercase() }

    private fun found(pattern: String, path: String): String =
        assertNotNull(Regex(pattern).find(File("..", path).readText()), path).groupValues[1].trim()

    @Test
    fun `the naming check covers every game`() {
        assertEquals(folders, found("""jeux: (.+)""", ".github/workflows/android.yml"))
        assertEquals(folders, found("""avant d'envoyer du Kotlin : `([^`]+)`""", "AGENTS.md"))
    }

    @Test
    fun `every game has its own full game, interruption and repository tests`() {
        val names = File("src").walk().filter { it.extension == "kt" }.map { it.nameWithoutExtension }.toSet()
        val expected = GameType.entries.flatMap { game ->
            listOf("FullGameTest", "InterruptedWriteTest", "RepositoryTest").map { game.codeName + it }
        }
        assertEquals(emptyList(), expected.filter { it !in names }, "Tests manquants")
    }
}
