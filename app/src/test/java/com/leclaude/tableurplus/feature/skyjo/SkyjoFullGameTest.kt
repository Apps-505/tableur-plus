package com.leclaude.tableurplus.feature.skyjo

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.testing.FullGameTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/** Une partie de Skyjo entière, à l'écran : création, quatre manches, fin à la limite. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class SkyjoFullGameTest : FullGameTest() {

    private val players = listOf("Camille", "Paul", "Léa")

    /** [scores] : score des cartes, dans l'ordre des joueurs. */
    private fun playRound(number: Int, closer: String, scores: List<Int>) {
        scrollAndTap("Saisir la manche $number")
        waitFor("Qui a fermé ?")
        chooseCloser(closer)
        players.zip(scores).forEach { (name, cards) -> type(name, cards) }
        scrollAndTap("Valider la manche")
    }

    private fun chooseCloser(name: String) {
        composeRule.onNode(hasText(name) and hasClickAction() and hasSetTextAction().not()).performClick()
    }

    @Test
    fun aGameIsPlayedFromItsCreationToTheLimit() {
        startNewGame("Skyjo", players)
        tap("Skyjobar")
        tap("Commencer la partie")
        waitFor("Saisir la manche 1")

        // Camille ferme avec 5, le plus petit : Coup double, 0. Paul : palier 25 → 15.
        playRound(1, closer = "Camille", scores = listOf(5, 25, 30))
        waitFor("Saisir la manche 2")
        assertEquals(listOf("1. Camille 0", "2. Paul 15", "3. Léa 30"), ranking(players))

        // Paul ferme avec 20, raté : 40.
        playRound(2, closer = "Paul", scores = listOf(10, 20, 40))
        waitFor("Saisir la manche 3")
        assertEquals(listOf("1. Camille 10", "2. Paul 55", "3. Léa 70"), ranking(players))

        // Léa ferme avec 2 : Coup double, −3. Paul : pile 100, Sauvetage → 50.
        playRound(3, closer = "Léa", scores = listOf(45, 45, 2))
        waitFor("Saisir la manche 4")
        assertEquals(listOf("1. Paul 50", "2. Camille 55", "3. Léa 67"), ranking(players))

        // Camille ferme avec 3 : Coup double, −2. Léa dépasse 100 : la partie s'arrête.
        playRound(4, closer = "Camille", scores = listOf(3, 8, 35))
        tap("Plus tard")
        waitFor("Partie terminée")
        waitFor("Camille a gagné")
        assertEquals(listOf("1. Camille 53", "2. Paul 58", "3. Léa 102"), ranking(players))
    }
}
