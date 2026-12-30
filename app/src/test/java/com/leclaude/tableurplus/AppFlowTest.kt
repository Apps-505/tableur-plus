package com.leclaude.tableurplus

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.series.SeriesChoice
import com.leclaude.tableurplus.domain.settings.SettingsRepository
import com.leclaude.tableurplus.domain.settings.ThemeMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.testing.FreshAppRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.Boolean
import kotlin.String

/** Parcours dans la vraie application : navigation, injection et base Room. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class AppFlowTest {

    @get:Rule(order = 0)
    val freshApp = FreshAppRule()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) = composeRule.onNodeWithText(text).performClick()

    private fun back() = composeRule.onNodeWithContentDescription("Retour").performClick()

    private fun waitFor(text: String, substring: Boolean = false) = composeRule.waitUntil(TIMEOUT_MS) {
        composeRule.onAllNodesWithText(text, substring).fetchSemanticsNodes().isNotEmpty()
    }

    /** Premier lancement : pas de restauration, puis thème choisi dans le volet « Réglages ». */
    private fun startWithoutBackupInDarkTheme(settings: SettingsRepository) {
        waitFor("Restaurer une sauvegarde ?")
        tap("Commencer sans")
        waitFor("Prêts à jouer ?")
        composeRule.onNodeWithContentDescription("Réglages").performClick()
        waitFor("Pas encore de sauvegarde")
        tap("Sombre")
        composeRule.waitUntil(TIMEOUT_MS) {
            runBlocking { settings.observeThemeMode().first() } == ThemeMode.DARK
        }
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
    }

    /** La partie suivante d'une série reprend ses réglages et rejoint la série ; Retour revient à l'accueil. */
    private fun playTheNextGameOfTheSeries() {
        waitFor("Réveillon")
        tap("Réveillon")
        waitFor("Partie suivante")
        tap("Partie suivante")
        waitFor("100 points, sans variante")
        tap("Commencer la partie")
        waitFor("Réveillon · partie 2")
        back()
        waitFor("Réveillon · partie 2")
    }

    private fun openThePlayerStats() {
        tap("Joueurs")
        waitFor("Paul")
        tap("Paul")
        waitFor("Pas encore de partie terminée.")
        back()
        tap("Accueil")
    }

    /** Fin de partie : statistiques comparées, puis « Rejouer » de la partie, de l'accueil et de l'historique. */
    private fun replayAFinishedGame(skyjo: SkyjoRepository) {
        waitFor("Reprendre")
        tap("Reprendre")
        waitFor("Saisir la manche 1")
        runBlocking { skyjo.finishGame(skyjo.observeGames().first().maxOf { it.id }) }
        waitFor("Statistiques")
        tap("Statistiques")
        waitFor("Joueurs de cette partie")
        back()
        waitFor("Statistiques")
        replay()
        waitFor("Statistiques")
        tap("Accueil")
        waitFor("Dernières parties")
        replay()
        waitFor("Dernières parties")
        tap("Détails")
        waitFor("Statistiques")
        back()

        waitFor("Historique")
        tap("Historique")
        waitFor("Terminées")
        tap("Terminées")
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Pas encore de manche").fetchSemanticsNodes().size == 1
        }
        tap("Pas encore de manche")
        waitFor("Rejouer")
        replay()
        // Partie ouverte depuis l'historique : « Accueil » ne revient pas à l'historique.
        waitFor("Détails")
        tap("Détails")
        waitFor("Statistiques")
        tap("Accueil")
        waitFor("Dernières parties")
        waitFor("Nouvelle partie")
    }

    /** Des parties terminées, mais moins de cinq : la page s'ouvre sans rang, et Retour revient aux joueurs. */
    private fun openTheRanking() {
        tap("Joueurs")
        waitFor("Classement")
        tap("Personne n’est encore classé")
        waitFor("Moins de 5 parties terminées")
        tap("Papayoo")
        composeRule.waitUntil(TIMEOUT_MS) { composeRule.onAllNodesWithText("Camille").fetchSemanticsNodes().isEmpty() }
        tap("Skyjo")
        waitFor("Camille")
        // Les statistiques s'ouvrent sur le même jeu.
        tap("Camille")
        waitFor("Moyenne par manche")
        openTheAchievements()
        back()
        waitFor("Moins de 5 parties terminées")
        back()
        waitFor("Ajouter un joueur")
        tap("Accueil")
        waitFor("Dernières parties")
    }

    /** Aucune manche jouée : la page explique comment obtenir un succès, et mène à une nouvelle partie. */
    private fun openTheAchievements() {
        tap("Succès")
        waitFor("Succès : 0 sur 21")
        tap("Nouvelle partie")
        waitFor("Dernière partie")
        back()
        waitFor("Succès : 0 sur 21")
        back()
        waitFor("Moyenne par manche")
    }

    /** « Rejouer » reprend le jeu et les réglages de la partie ; Retour revient à l'écran d'avant. */
    private fun replay() {
        tap("Rejouer")
        waitFor("Mêmes réglages")
        waitFor("100 points, sans variante")
        waitFor("Réveillon")
        back()
    }

    /** Un seul parcours : la base est gardée d'un test à l'autre. */
    @Test
    fun playersAreAddedThenAGameStartsFromTheLastOne() {
        val koin = GlobalContext.get()
        startWithoutBackupInDarkTheme(koin.get())
        tap("Joueurs")
        waitFor("Aucun joueur")
        // Ajoutés sans passer par la fenêtre, qui bloque Robolectric (testée sur l'émulateur).
        val players = runBlocking {
            listOf("Camille", "Paul", "Léa").map { koin.get<PlayerRepository>().addPlayer(it, "fox").getOrThrow() }
        }
        waitFor("Camille")
        composeRule.onAllNodesWithText("Aucune partie").assertCountEquals(players.size)

        val skyjo = SkyjoGameSetup(players.map { it.id }, SkyjoGameMode.CLASSIC.settings)
        runBlocking {
            val gameId = koin.get<SkyjoRepository>().createGame(skyjo)
            koin.get<SeriesRepository>().setSeries(gameId, SeriesChoice(created = listOf("Réveillon")))
        }
        tap("Accueil")
        waitFor("Reprendre")
        tap("Reprendre")
        waitFor("Saisir la manche 1")
        tap("Saisir la manche 1")
        waitFor("Qui a fermé ?")
        back()
        waitFor("Saisir la manche 1")
        back()
        waitFor("Reprendre")

        val setup = PapayooGameSetup(players.map { it.id }, PapayooVariants.NONE)
        runBlocking { koin.get<PapayooRepository>().createGame(setup, target = 420) }
        waitFor("cible 420", substring = true)
        tap("Nouvelle partie")
        waitFor("420 points")
        // Les réglages de chaque jeu restent en place quand on passe d'un jeu à l'autre.
        tap("Skyjo")
        waitFor("100 points, sans variante")
        tap("Papayoo")
        waitFor("420 points")
        // Sans donneur, le bouton du bas mène à son choix.
        composeRule.onNodeWithText("Choisir qui distribue").assertIsEnabled()
        composeRule.onNodeWithContentDescription("Premier donneur : Paul").performClick()
        waitFor("Paul commence, sens horaire")
        tap("Commencer la partie")
        waitFor("Donneur : Paul")
        tap("Lancer la manche 1")
        waitFor("Lancer le dé")
        back()
        waitFor("Lancer la manche 1")
        back()

        waitFor("Historique")
        tap("Historique")
        waitFor("Terminées")
        // Les deux parties de Papayoo sont cachées : il ne reste que celle de Skyjo, dépliée puis ouverte.
        composeRule.onNode(isToggleable() and hasContentDescription("Skyjo")).performClick()
        tap("Pas encore de manche")
        waitFor("Ouvrir")
        tap("Ouvrir")
        waitFor("Saisir la manche 1")
        back()

        playTheNextGameOfTheSeries()
        openThePlayerStats()
        replayAFinishedGame(koin.get())
        openTheRanking()
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
