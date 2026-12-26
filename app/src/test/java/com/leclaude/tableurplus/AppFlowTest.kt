package com.leclaude.tableurplus

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.repository.PlayerRepository
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertTrue

/** Parcours dans la vraie application : navigation, injection et base Room. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class AppFlowTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) = composeRule.onNodeWithText(text).performClick()

    private fun waitFor(text: String) =
        composeRule.waitUntil(TIMEOUT_MS) { composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun theTabsOpenThePlayersThenTheHome() {
        tap("Joueurs")
        waitFor("Aucun joueur")
        // Ajouté sans passer par la fenêtre, qui bloque Robolectric (testée sur l'émulateur).
        runBlocking { assertTrue(GlobalContext.get().get<PlayerRepository>().addPlayer("Camille", "fox").isSuccess) }
        waitFor("Camille")
        composeRule.onNodeWithText("Aucune partie").assertExists()
        tap("Accueil")
        waitFor("Tableur Plus")
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
