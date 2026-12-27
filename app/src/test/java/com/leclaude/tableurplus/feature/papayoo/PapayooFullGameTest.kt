package com.leclaude.tableurplus.feature.papayoo

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.testing.FullGameTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/** Une partie de Papayoo entière, à l'écran : création, trois manches, fin à la cible. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class PapayooFullGameTest : FullGameTest() {

    private val players = listOf("Camille", "Paul", "Léa")

    /** Saisit les points de [typed], accepte les scores proposés et désigne qui a le Payoo 1. */
    private fun playRound(number: Int, typed: Map<String, Int>, suggested: Map<String, Int>, payooOne: String) {
        scrollAndTap("Lancer la manche $number")
        scrollAndTap("Manche jouée : saisir les points")
        waitFor("Fin de manche $number")
        typed.forEach { (name, points) -> type(name, points) }
        suggested.forEach { (name, points) -> tapDescribed("$name : mettre $points") }
        choosePayooOneHolder(payooOne)
        scrollAndTap("Valider la manche")
    }

    /** Le nom de chaque joueur est proposé deux fois : pour le Papayoo, puis pour le Payoo 1. */
    private fun choosePayooOneHolder(name: String) {
        scrollTo(hasText("le Payoo 1 (bonus −10)"))
        val choices = composeRule.onAllNodes(hasText(name) and hasClickAction() and hasSetTextAction().not())
        choices.assertCountEquals(2)[1].performScrollTo().performClick()
    }

    /** Manche enregistrée : son prochain donneur, sous le tableau des manches, puis retour au classement, en haut. */
    private fun waitForDealer(name: String) {
        scrollTo(hasText("Donneur : $name"))
        scrollTo(hasText("1."))
    }

    /** Cible 250, Grand Chelem et Payoo 1 bonus. */
    private fun chooseTargetAndVariants() {
        tapDescribed("Modifier le score cible")
        tap("250")
        tap("Terminé")
        tapDescribed("Modifier les variantes")
        tap("Désactivées : règles de base uniquement")
        tap("Grand Chelem")
        tap("Payoo 1 bonus")
        tap("Terminé")
        waitFor("250 points")
        waitFor("Grand Chelem, Payoo 1 bonus")
    }

    @Test
    fun aGameIsPlayedFromItsCreationToTheTarget() {
        startNewGame("Papayoo", players)
        tapDescribed("Premier donneur : Paul")
        chooseTargetAndVariants()
        tap("Commencer la partie")
        waitFor("Donneur : Paul")

        // Léa a le Payoo 1 : 60 − 10. Totaux : Camille 100, Paul 90, Léa 50.
        playRound(1, mapOf("Camille" to 100, "Paul" to 90), mapOf("Léa" to 60), payooOne = "Léa")
        waitForDealer("Léa")
        assertEquals(listOf("1. Léa 50", "2. Paul 90", "3. Camille 100"), ranking(players))

        // Paul a le Payoo 1 : 40 − 10. Totaux : Camille 170, Paul 120, Léa 190.
        playRound(2, mapOf("Camille" to 70, "Paul" to 40), mapOf("Léa" to 140), payooOne = "Paul")
        waitForDealer("Camille")
        assertEquals(listOf("1. Paul 120", "2. Camille 170", "3. Léa 190"), ranking(players))

        // Grand Chelem de Paul, Payoo 1 compris : −10, et 250 pour les deux autres, qui dépassent la cible de 250.
        playRound(3, mapOf("Paul" to 250), mapOf("Camille" to 0, "Léa" to 0), payooOne = "Paul")
        tap("Plus tard")
        waitFor("Partie terminée")
        waitFor("Paul a gagné")
        assertEquals(listOf("1. Paul 110", "2. Camille 420", "3. Léa 440"), ranking(players))
    }
}
