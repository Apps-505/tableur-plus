package com.leclaude.tableurplus.testing

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.leclaude.tableurplus.MainActivity
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.koin.core.context.GlobalContext

/** Gestes communs aux parties jouées en entier dans la vraie application, de la création à la fin. */
abstract class FullGameTest {

    @get:Rule(order = 0)
    val freshApp = FreshAppRule()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    protected fun waitFor(text: String) = waitFor(hasText(text))

    protected fun tap(text: String) = tap(hasText(text))

    protected fun tapDescribed(description: String) = tap(hasContentDescription(description))

    /** Fait défiler la page jusqu'à [text], puis le touche. */
    protected fun scrollAndTap(text: String) {
        scrollTo(hasText(text) and isEnabled())
        tap(text)
    }

    /** Fait défiler la page jusqu'à l'élément décrit par [description], puis le touche. */
    protected fun scrollAndTapDescribed(description: String) {
        val node = hasContentDescription(description)
        scrollTo(node)
        composeRule.onNode(node).performScrollTo().performClick()
    }

    /** Tape [points] dans la case du joueur [name]. */
    protected fun type(name: String, points: Int) {
        val field = hasSetTextAction() and hasContentDescription(name)
        scrollTo(field)
        composeRule.onNode(field).performScrollTo().performTextInput(points.toString())
    }

    /**
     * Fait défiler la page jusqu'à [node]. L'écran suivant ne s'ouvre qu'une fois la base écrite, puis relue : en
     * attendant, la page affichée est encore la précédente, ou vide.
     */
    protected fun scrollTo(node: SemanticsMatcher) = composeRule.waitUntil(TIMEOUT_MS) {
        try {
            composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(node)
            true
        } catch (_: AssertionError) {
            false
        }
    }

    private fun tap(node: SemanticsMatcher) {
        waitFor(node and isEnabled())
        composeRule.onNode(node).performClick()
    }

    private fun waitFor(node: SemanticsMatcher) = composeRule.waitUntil(TIMEOUT_MS) {
        composeRule.onAllNodes(node).fetchSemanticsNodes().isNotEmpty()
    }

    /** Premier lancement, joueurs ajoutés, puis « Nouvelle partie » avec ces joueurs à table. */
    protected fun startNewGame(game: String, players: List<String>) {
        tap("Commencer sans")
        waitFor("Prêts à jouer ?")
        // Ajoutés sans passer par la fenêtre, qui bloque Robolectric (testée sur l'émulateur).
        val repository = GlobalContext.get().get<PlayerRepository>()
        runBlocking { players.map { repository.addPlayer(it, "fox").getOrThrow() } }
        tap("Nouvelle partie")
        tap(game)
        tap("Choisir les joueurs")
        players.forEach { tapDescribed("Ajouter $it à la table") }
        tap("Terminé")
    }

    /** Classement affiché : « 1. Paul 110 ». */
    protected fun ranking(players: List<String>): List<String> {
        val texts = composeRule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsProperties.Text)?.joinToString("") }
        return players.indices.map { index ->
            val line = texts.dropWhile { it != "${index + 1}." }.drop(1)
                .takeWhile { it != "${index + 2}." }.take(LINE_TEXTS)
            val name = line.first { it in players }
            "${index + 1}. $name ${line.last { text -> text.all { it.isDigit() || it == '−' } }}"
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L

        /** Une ligne du classement : nom, points restants (Papayoo), dernière manche et total. */
        const val LINE_TEXTS = 4
    }
}
