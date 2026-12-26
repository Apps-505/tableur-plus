package com.leclaude.tableurplus

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.repository.PapayooRepository
import com.leclaude.tableurplus.data.repository.PlayerRepository
import com.leclaude.tableurplus.data.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.GameSetup
import com.leclaude.tableurplus.domain.skyjo.model.GameMode
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.leclaude.tableurplus.domain.skyjo.rules.GameSetup as SkyjoSetup

/** Parcours dans la vraie application : navigation, injection et base Room. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class AppFlowTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) = composeRule.onNodeWithText(text).performClick()

    private fun back() = composeRule.onNodeWithContentDescription("Retour").performClick()

    private fun waitFor(text: String, substring: Boolean = false) = composeRule.waitUntil(TIMEOUT_MS) {
        composeRule.onAllNodesWithText(text, substring).fetchSemanticsNodes().isNotEmpty()
    }

    /** Un seul parcours : la base est gardée d'un test à l'autre. */
    @Test
    fun playersAreAddedThenAGameStartsFromTheLastOne() {
        val koin = GlobalContext.get()
        waitFor("Prêts à jouer ?")
        tap("Joueurs")
        waitFor("Aucun joueur")
        // Ajoutés sans passer par la fenêtre, qui bloque Robolectric (testée sur l'émulateur).
        val players = runBlocking {
            listOf("Camille", "Paul", "Léa").map { koin.get<PlayerRepository>().addPlayer(it, "fox").getOrThrow() }
        }
        waitFor("Camille")
        composeRule.onAllNodesWithText("Aucune partie").assertCountEquals(players.size)

        val skyjo = SkyjoSetup(players.map { it.id }, GameMode.CLASSIC.settings)
        runBlocking { koin.get<SkyjoRepository>().createGame(skyjo) }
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

        val setup = GameSetup(players.map { it.id }, PapayooVariants.NONE)
        runBlocking { koin.get<PapayooRepository>().createGame(setup, target = 420) }
        waitFor("cible 420", substring = true)
        tap("Nouvelle partie")
        waitFor("420 points")
        // Les réglages de chaque jeu restent en place quand on passe d'un jeu à l'autre.
        tap("Skyjo")
        waitFor("100 points, sans variante")
        tap("Papayoo")
        waitFor("420 points")
        composeRule.onNodeWithContentDescription("Premier donneur : Paul").performClick()
        waitFor("Paul commence, sens horaire")
        tap("Commencer la partie")
        waitFor("Donneur : Paul")
        tap("Lancer la manche 1")
        waitFor("Lancer le dé")
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
