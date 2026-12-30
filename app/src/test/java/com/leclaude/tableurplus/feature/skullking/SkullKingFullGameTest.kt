package com.leclaude.tableurplus.feature.skullking

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.testing.FullGameTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/** Une partie de Skull King à l'écran : création avec une variante, trois manches, arrêt à la main, puis reprise. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class SkullKingFullGameTest : FullGameTest() {

    override val game = "Skull King"
    override val canBeChanged = false

    /** [lines] : mise, plis et bonus de chacun, dans l'ordre des joueurs. */
    private fun playRound(number: Int, lines: List<List<Int>>, lostTrick: String? = null) {
        scrollAndTap("Lancer la manche $number")
        waitFor("Mises")
        players.zip(lines).forEach { (name, line) -> type("Mise de $name", line[0]) }
        scrollAndTap("Manche jouée : saisir les plis")
        waitFor("Plis remportés")
        players.zip(lines).forEach { (name, line) ->
            type("Plis de $name", line[1])
            line.getOrNull(2)?.let { type("Bonus de $name", it) }
        }
        lostTrick?.let(::scrollAndTap)
        scrollAndTap("Valider la manche")
        waitFor("Lancer la manche ${number + 1}")
    }

    override fun startAndPlayFirstRound() {
        tapDescribed("Premier donneur : Paul")
        waitFor("Paul distribue, Léa commence")
        tap("Commencer la partie")
        waitFor("1 carte · Paul distribue, Léa commence")
        // Camille 0/0 à 1 carte : 10. Paul 1/1 et 10 de bonus : 30. Léa 1/0 : −10.
        playRound(1, listOf(listOf(0, 0), listOf(1, 1, 10), listOf(1, 0)))
        waitFor("2 cartes · Léa distribue, Camille commence")
    }

    @Test
    fun aGameIsPlayedFromItsCreationToItsWinner() {
        startNewGame()
        tapDescribed("Modifier les variantes")
        tap("Kraken")
        tap("Terminé")
        waitFor("Kraken")
        startAndPlayFirstRound()
        assertEquals(listOf("1. Paul 30", "2. Camille 10", "3. Léa −10"), ranking())

        // Un pli détruit. Camille 1/1 : 20. Paul 0/0 à 2 cartes : 20. Léa 1/0 : −10.
        playRound(2, listOf(listOf(1, 1), listOf(0, 0), listOf(1, 0)), lostTrick = "1 pli détruit par le Kraken")
        assertEquals(listOf("1. Paul 50", "2. Camille 30", "3. Léa −20"), ranking())

        // Camille 2/2 et 30 de bonus : 70. Paul 0/1 à 3 cartes : −30. Léa 0/0 : 30.
        playRound(3, listOf(listOf(2, 2, 30), listOf(0, 1), listOf(0, 0)))
        assertEquals(listOf("1. Camille 100", "2. Paul 20", "3. Léa 10"), ranking())

        scrollAndTap("Terminer la partie")
        tap("Terminer")
        tap("Plus tard")
        waitFor("Partie terminée")
        waitFor("Camille a gagné")
        scrollAndTap("Reprendre")
        waitFor("Lancer la manche 4")
    }
}
