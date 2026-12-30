package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.feature.game.DeleteGameButton
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import com.leclaude.tableurplus.feature.gamelist.GameSummary
import com.leclaude.tableurplus.feature.history.HistoryActions
import com.leclaude.tableurplus.feature.history.HistoryFilter
import com.leclaude.tableurplus.feature.history.HistoryScreen
import com.leclaude.tableurplus.feature.history.HistoryStatus
import com.leclaude.tableurplus.feature.history.HistoryUiMapper
import com.leclaude.tableurplus.feature.history.HistoryUiState
import com.leclaude.tableurplus.feature.history.historyKey
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.savedGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.navigation.BottomBar
import com.leclaude.tableurplus.ui.navigation.TopLevel
import kotlinx.coroutines.flow.map
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

/** Historique : liste, partie dépliée, filtres et suppression d'une partie. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class HistoryScreenshotTest : ScreenshotTest() {

    private fun at(date: String) = LocalDateTime.parse(date).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val now = at("2026-12-26T18:00")
    private val rounds = listOf(SampleGames.round(100, 20, 60, 40, 30), SampleGames.round(50, 50, 50, 10, 90))

    private val games = GameSummaries.of(
        savedGames(
            papayoo = listOf(
                SampleGames.game(rounds, id = 1).copy(
                    lastActivityAt = at("2026-12-25T22:40"),
                    finish = PapayooFinishState(at = 1, manual = true),
                ),
                SampleGames.game(rounds.take(1), id = 3).copy(lastActivityAt = at("2026-12-12T21:15")),
                SampleGames.game(emptyList(), id = 5).copy(lastActivityAt = at("2025-11-08T20:00")),
            ),
            skyjo = listOf(
                SkyjoGames.skyjobar().copy(id = 2, lastActivityAt = at("2026-12-26T14:05")),
                SkyjoGames.game(SkyjoGameMode.CLASSIC.settings, SkyjoGames.round(4, 4, 31, 18))
                    .copy(
                        id = 4,
                        lastActivityAt = at("2026-11-21T20:00"),
                        finish = SkyjoFinishState(at = 1, manual = true),
                    ),
            ),
        ),
    )

    /** Parties de deux compteurs, dont une en cours. */
    private val counterGames = GameSummaries.of(
        savedGames(
            counter = listOf(
                CounterGames.game(CounterGames.round(310, 120, 80), CounterGames.round(90, 250, -40))
                    .copy(id = 21, lastActivityAt = at("2026-12-26T14:05")),
                CounterGames.game(CounterGames.round(4, 7, 5), counter = CounterGames.golf)
                    .copy(
                        id = 22,
                        lastActivityAt = at("2026-12-20T20:00"),
                        finish = CounterFinishState(at = 1, manual = true),
                    ),
            ),
        ),
    )

    private fun state(
        filter: HistoryFilter = HistoryFilter(),
        series: List<Series> = emptyList(),
        games: List<GameSummary> = this.games,
    ) = HistoryUiState(
        loading = false,
        now = now,
        filter = filter,
        hasGames = true,
        months = HistoryUiMapper.map(games, SampleGames.players, filter, now, series),
    )

    @Composable
    private fun History(state: HistoryUiState, open: Long? = null) = Column {
        Box(Modifier.weight(1f)) {
            HistoryScreen(state, HistoryActions(), initiallyOpen = open?.let { historyKey(it) })
        }
        BottomBar(TopLevel.HISTORY, onSelect = {})
    }

    @Test
    fun list() = capture("history") { History(state()) }

    @Test
    fun openGame() = capture("history_open") { History(state(), open = 1) }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1000dp-xhdpi")
    fun openGameSmallPhone() = capture("history_open_small") { History(state(), open = 1) }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1000dp-xhdpi")
    fun openGameInProgress() = capture("history_open_current_small") { History(state(), open = 3) }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h1000dp-xhdpi")
    fun openGameEnglish() = capture("history_open_en") { History(state(), open = 1) }

    @Test
    fun openGameDark() = capture("history_open_dark", darkTheme = true) { History(state(), open = 2) }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h640dp-xhdpi")
    fun filteredSmallPhone() = capture("history_filtered_en") {
        History(state(HistoryFilter(query = "lea", game = PlayableGame.PAPAYOO, status = HistoryStatus.IN_PROGRESS)))
    }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun series() = capture("history_series") {
        History(state(series = listOf(Series(1, PlayedGame(GameType.PAPAYOO), "Réveillon", setOf(1, 3)))))
    }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1000dp-xhdpi")
    fun counters() = capture("history_counters_small") {
        History(state(HistoryFilter(game = PlayableGame.COUNTER), games = games + counterGames), open = 21)
    }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1000dp-xhdpi")
    fun skullKing() = capture("history_skull_king_small") {
        val game = SkullKingSampleGames.game(SkullKingSampleGames.fiveRounds, SkullKingVariants(kraken = true))
            .copy(id = 31, lastActivityAt = at("2026-12-26T14:05"))
        val skullKing = GameSummaries.of(savedGames(skullKing = listOf(game)))
        History(state(HistoryFilter(game = PlayableGame.SKULL_KING), games = games + skullKing), open = 31)
    }

    @Test
    fun noMatch() = capture("history_no_match") { History(state(HistoryFilter(query = "Zoé"))) }

    @Test
    fun empty() = capture("history_empty") { History(HistoryUiState(loading = false)) }

    @Test
    fun deleteGame() = capture(
        "game_delete",
        screen = true,
        prepare = { onNodeWithText("Supprimer la partie").performClick() },
    ) { DeleteGameButton(onDelete = {}) }
}
