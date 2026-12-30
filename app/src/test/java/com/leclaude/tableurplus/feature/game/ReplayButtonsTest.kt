package com.leclaude.tableurplus.feature.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.feature.gamelist.GameListItem
import com.leclaude.tableurplus.feature.gamelist.GameRowUi
import com.leclaude.tableurplus.feature.gamelist.GameSettingsUi
import com.leclaude.tableurplus.feature.gamelist.LeaderUi
import com.leclaude.tableurplus.feature.history.HistoryActions
import com.leclaude.tableurplus.feature.history.HistoryCard
import com.leclaude.tableurplus.feature.home.FinishedGameUi
import com.leclaude.tableurplus.feature.home.HomeActions
import com.leclaude.tableurplus.feature.home.HomeScreen
import com.leclaude.tableurplus.feature.home.HomeUiState
import com.leclaude.tableurplus.feature.series.SeriesActions
import com.leclaude.tableurplus.feature.series.SeriesGameUi
import com.leclaude.tableurplus.feature.series.SeriesScreen
import com.leclaude.tableurplus.feature.series.SeriesTableUi
import com.leclaude.tableurplus.feature.series.SeriesUi
import com.leclaude.tableurplus.feature.series.SeriesUiState
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownGame
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Boutons d'une partie terminée ou en cours, sur tous les écrans qui les proposent. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w360dp-h800dp-xhdpi")
class ReplayButtonsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val done = mutableListOf<String>()
    private val settings = GameSettingsUi.Papayoo(350, emptyList())

    private fun game(finished: Boolean) =
        GameListItem(PlayableGame.SKYJO, 7, listOf(LeaderUi("Paul", 1)), finished, 3, 5, savedAt = 1)

    private fun log(action: String): (ShownGame, Long) -> Unit = { game, id -> done += "$action $game $id" }

    private fun show(content: @Composable () -> Unit) =
        composeRule.setContent { TableurPlusTheme(darkTheme = false, content = content) }

    private fun tap(vararg labels: String) = labels.forEach { composeRule.onNodeWithText(it).performClick() }

    private fun showHistory(finished: Boolean) = show {
        val actions = HistoryActions(
            onOpen = log("open"),
            onReplay = log("replay"),
            onDuplicate = log("duplicate"),
            onEditSeries = log("series"),
        )
        HistoryCard(GameRowUi(game(finished), emptyList(), settings), now = 1, open = true, onToggle = {}, actions)
    }

    private fun showSeries(finished: Boolean) = show {
        val table = SeriesTableUi(emptyList(), emptyList(), emptyList(), running = !finished)
        val games = listOf(SeriesGameUi(1, GameRowUi(game(finished), emptyList(), settings)))
        val series = SeriesUi(1, "Réveillon", PlayableGame.SKYJO, table, games, others = emptyList())
        val state = SeriesUiState(loading = false, now = 1, series = series)
        SeriesScreen(state, SeriesActions(onOpenGame = log("open")), initiallyOpen = 7)
    }

    @Test
    fun `a finished game leads home or to the same settings`() {
        show { FinishedGameButtons(FinishedGameActions(onHome = { done += "home" }, onReplay = { done += "replay" })) }
        tap("Accueil", "Rejouer")
        assertEquals(listOf("home", "replay"), done)
        composeRule.onAllNodesWithText("Nouvelle partie").assertCountEquals(0)
    }

    @Test
    fun `the home screen replays or shows the last game, and still starts a new one`() {
        val state =
            HomeUiState(loading = false, now = 1, finishedGame = FinishedGameUi(game(finished = true), settings))
        show { HomeScreen(state, HomeActions({ done += "new" }, log("open"), log("replay"))) }
        tap("Rejouer", "Détails", "Nouvelle partie")
        assertEquals(listOf("replay SKYJO 7", "open SKYJO 7", "new"), done)
    }

    @Test
    fun `the history replays or shows a finished game`() {
        showHistory(finished = true)
        tap("Rejouer", "Détails", "Dupliquer", "Ajouter à une série")
        assertEquals(listOf("replay SKYJO 7", "open SKYJO 7", "duplicate SKYJO 7", "series SKYJO 7"), done)
        composeRule.onAllNodesWithText("Ouvrir").assertCountEquals(0)
    }

    @Test
    fun `the history opens a game in progress, without replaying it`() {
        showHistory(finished = false)
        tap("Ouvrir", "Dupliquer", "Ajouter à une série")
        assertEquals(listOf("open SKYJO 7", "duplicate SKYJO 7", "series SKYJO 7"), done)
        composeRule.onAllNodesWithText("Rejouer").assertCountEquals(0)
    }

    @Test
    fun `a series shows a finished game`() {
        showSeries(finished = true)
        tap("Détails")
        assertEquals(listOf("open SKYJO 7"), done)
        composeRule.onAllNodesWithText("Ouvrir").assertCountEquals(0)
    }

    @Test
    fun `a series opens a game in progress`() {
        showSeries(finished = false)
        tap("Ouvrir")
        assertEquals(listOf("open SKYJO 7"), done)
        composeRule.onAllNodesWithText("Détails").assertCountEquals(0)
    }
}
