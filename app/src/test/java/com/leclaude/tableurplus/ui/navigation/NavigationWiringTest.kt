package com.leclaude.tableurplus.ui.navigation

import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.testing.codeName
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Ce que le compilateur ne voit pas dans la navigation : un écran déclaré mais jamais ouvert, une adresse web absente
 * ou en double, un écran de saisie que la bannière « nouvelle version » pourrait effacer, un ViewModel absent de Koin.
 * Le code est relu comme un texte : ces listes ne se comparent pas autrement.
 */
class NavigationWiringTest {

    private val shared = File("../shared/src/commonMain/kotlin/com/leclaude/tableurplus")
    private val destinations = File(shared, "ui/navigation/Destinations.kt").readText()
    private val navigation =
        checkNotNull(File(shared, "ui/navigation").listFiles()).joinToString("\n") { it.readText() }
    private val declared = all("""data (?:object|class) (\w+Destination)\b""", destinations)

    private fun all(pattern: String, text: String): List<String> =
        Regex(pattern).findAll(text).map { it.groupValues[1] }.toList()

    @Test
    fun `every destination has its own web address`() {
        val addresses = all("""@SerialName\("([^"]+)"\)\s+data (?:object|class) \w+Destination\b""", destinations)
        assertTrue(declared.isNotEmpty())
        assertEquals(declared.size, addresses.size, "Destination sans @SerialName")
        assertEquals(addresses.distinct(), addresses, "Adresse en double")
    }

    @Test
    fun `every destination opens a screen`() =
        assertEquals(declared.sorted(), all("""composable<(\w+)>""", navigation).sorted())

    /** Écran ajouté : le déclarer dans `entryScreens` s'il contient une saisie, sinon dans cette liste. */
    @Test
    fun `the update banner never shows over an entry`() {
        val withoutEntry = setOf(
            "HomeDestination",
            "HistoryDestination",
            "PlayersDestination",
            "RankingDestination",
            "PlayerStatsDestination",
            "AchievementsDestination",
            "CompareStatsDestination",
            "SeriesDestination",
        ) + GameType.entries.map { "${it.codeName}GameDestination" }
        val entries =
            all("""(\w+)::class""", navigation.substringAfter("val entryScreens = listOf(").substringBefore("\n)"))
        assertEquals((declared - withoutEntry).sorted(), entries.sorted())
    }

    /** `KoinModulesTest` ne voit que les paramètres des ViewModels déclarés, pas ceux qui manquent. */
    @Test
    fun `every view model is declared in Koin`() {
        val written = shared.walk().filter { it.extension == "kt" }
            .flatMap { all("""(?m)^(?:internal )?class (\w+ViewModel)\b""", it.readText()) }.toList()
        val module = File(shared, "di/ViewModelModule.kt").readText()
        assertEquals(written.sorted(), all("""viewModelOf\(::(\w+)\)""", module).sorted())
    }
}
