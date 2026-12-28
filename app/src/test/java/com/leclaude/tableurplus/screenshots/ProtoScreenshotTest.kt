package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.rules.*
import com.leclaude.tableurplus.feature.gamelist.*
import com.leclaude.tableurplus.feature.history.*
import com.leclaude.tableurplus.feature.home.*
import com.leclaude.tableurplus.feature.papayoo.game.*
import com.leclaude.tableurplus.testing.*
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.navigation.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.*

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w360dp-h800dp-xhdpi")
class ProtoScreenshotTest : ScreenshotTest() {
    private val out = "../../../../../../../../../../tmp/claude-0/s/763273729849/scratchpad/proto/"
    private fun at(d: String) = LocalDateTime.parse(d).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val now = at("2026-12-26T18:00")
    private fun p(n: String, c: Int, t: Int, b: Int? = null) = HomePlayerUi(n, c, t, t / 350f, b)
    private fun r(id: Long, d: String, f: Boolean, l: LeaderUi, g: PlayableGame = PlayableGame.PAPAYOO) =
        GameListItem(g, id, listOf(l), f, 5, 7, at(d))
    private val players = listOf(p("Camille", 0, 118, 2), p("Hugo", 4, 65, 1), p("Inès", 5, 288), p("Léa", 2, 196, 3), p("Paul", 1, 361))
    private val state = HomeUiState(
        false, now,
        CurrentGameUi(PlayableGame.PAPAYOO, 1, players, at("2026-12-26T14:05"), GameSettingsUi.Papayoo(350, emptyList()), winners = listOf("Hugo")),
        listOf(
            r(3, "2026-12-25T22:40", false, LeaderUi("Camille", 0), PlayableGame.SKYJO),
            r(2, "2026-12-22T21:15", true, LeaderUi("Paul", 1)),
            r(4, "2026-12-12T20:00", true, LeaderUi("Inès", 2)),
        ),
    )
    @Composable private fun Home(v: String) { Proto.home = v
        Column { Box(Modifier.weight(1f)) { HomeScreen(state, HomeActions()) }; BottomBar(TopLevel.HOME, onSelect = {}) } }
    @Test fun a() = capture(out + "home_A") { Home("A") }
    @Test fun b() = capture(out + "home_B") { Home("B") }
    @Test fun c() = capture(out + "home_C") { Home("C") }
    @Test fun bDark() = capture(out + "home_B_dark", darkTheme = true) { Home("B") }
    @Test @Config(sdk = [35], qualifiers = "fr-w360dp-h640dp-xhdpi") fun a640() = capture(out + "home640_A") { Home("A") }
    @Test @Config(sdk = [35], qualifiers = "fr-w360dp-h640dp-xhdpi") fun b640() = capture(out + "home640_B") { Home("B") }

    private val rounds = listOf(SampleGames.round(100, 20, 60, 40, 30), SampleGames.round(50, 50, 50, 10, 90))
    private val done = SampleGames.game(rounds, id = 1).copy(lastActivityAt = at("2026-12-25T22:40"), createdAt = at("2026-12-25T20:40"), finish = PapayooFinishState(1, true))
    @Composable private fun Game() = PapayooGameScreen(PapayooGameUiState(false, PapayooGameUiMapper.map(done, SampleGames.players)), PapayooGameActions())
    @Test fun g() = capture(out + "game") { Game() }
    @Test fun gDark() = capture(out + "game_dark", darkTheme = true) { Game() }
    @Test @Config(sdk = [35], qualifiers = "en-w360dp-h800dp-xhdpi") fun gEn() = capture(out + "game_en") { Game() }

    @Composable private fun Hist(v: String, open: Long = 1) { Proto.history = v
        val games = GameSummaries.of(savedGames(papayoo = listOf(done, SampleGames.game(rounds.take(1), id = 3).copy(lastActivityAt = at("2026-12-12T21:15")))))
        val f = HistoryFilter()
        HistoryScreen(HistoryUiState(loading = false, now = now, filter = f, hasGames = true, months = HistoryUiMapper.map(games, SampleGames.players, f, now, emptyList())), HistoryActions(), initiallyOpen = historyKey(open)) }
    @Test fun h1() = capture(out + "hist3_1") { Hist("1") }
    @Test fun h2() = capture(out + "hist3_2") { Hist("2") }
    @Test fun h3() = capture(out + "hist3_3") { Hist("3") }
    @Test fun h4() = capture(out + "hist3_open") { Hist("1", 3) }
}
