package com.leclaude.tableurplus.feature.counter

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.FullGameTest
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Une partie de Belote entière, à l'écran : choix du compteur, trois manches, fin au score. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class CounterFullGameTest : FullGameTest() {

    override val game = "Compteurs"

    /** Créés sans passer par le volet, dont la case de texte bloque Robolectric (testé sur les téléphones simulés). */
    override suspend fun prepare() {
        val counters = GlobalContext.get().get<CounterRepository>()
        // Le dernier créé est choisi d'office.
        listOf(CounterGames.golf, CounterGames.belote.copy(end = CounterEnd.Target(300)))
            .forEach { assertTrue(counters.createCounter(it.copy(id = 0)).isSuccess) }
    }

    /** [scores] : dans l'ordre des joueurs. */
    private fun playRound(number: Int, scores: List<Int>) {
        scrollAndTap("Saisir la manche $number")
        waitFor("Points de la manche")
        players.zip(scores).forEach { (name, points) -> type(name, points) }
        scrollAndTap("Valider la manche")
    }

    override fun startAndPlayFirstRound() {
        tap("Commencer la partie")
        waitFor("Saisir la manche 1")
        playRound(1, listOf(100, 80, -20))
        waitFor("Saisir la manche 2")
    }

    @Test
    fun aGameIsPlayedFromItsCreationToItsScore() {
        startNewGame()
        // Le choix d'un compteur ne touche pas la table préparée pour l'autre.
        tap("Golf")
        waitFor("Choisir les joueurs")
        tap("Belote")
        startAndPlayFirstRound()
        assertEquals(listOf("1. Camille 100", "2. Paul 80", "3. Léa −20"), ranking())

        playRound(2, listOf(0, 150, 45))
        waitFor("Saisir la manche 3")
        assertEquals(listOf("1. Paul 230", "2. Camille 100", "3. Léa 25"), ranking())

        // Camille et Paul dépassent 300 : le plus grand total gagne.
        playRound(3, listOf(210, 75, 0))
        tap("Plus tard")
        waitFor("Partie terminée")
        waitFor("Camille a gagné")
        assertEquals(listOf("1. Camille 310", "2. Paul 305", "3. Léa 25"), ranking())
    }
}
