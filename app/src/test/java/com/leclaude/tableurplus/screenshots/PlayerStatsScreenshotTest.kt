package com.leclaude.tableurplus.screenshots

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.stats.CounterPlayerStats
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.stats.PapayooPlayerStats
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.stats.SkullKingPlayerStats
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.stats.SkyjoPlayerStats
import com.leclaude.tableurplus.feature.players.playerRows
import com.leclaude.tableurplus.feature.stats.CompareStatsScreen
import com.leclaude.tableurplus.feature.stats.CompareStatsUiMapper
import com.leclaude.tableurplus.feature.stats.CompareStatsUiState
import com.leclaude.tableurplus.feature.stats.GameStatsUi
import com.leclaude.tableurplus.feature.stats.PlayerStatsScreen
import com.leclaude.tableurplus.feature.stats.PlayerStatsUiMapper
import com.leclaude.tableurplus.feature.stats.PlayerStatsUiState
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownCounter
import kotlinx.coroutines.flow.map
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.String

/** Statistiques d'un joueur : tous les jeux, un seul, ou aucune partie. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class PlayerStatsScreenshotTest : ScreenshotTest() {

    private fun at(date: String) = LocalDateTime.parse(date).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val now = at("2026-12-26T18:00")

    private val papayoo = listOf(
        listOf(SampleGames.round(60, 50, 50, 40, 50, papayoo = 0), SampleGames.round(10, 90, 50, 50, 50)),
        listOf(
            SampleGames.round(30, 20, 60, 70, 70, bets = mapOf(0 to 30)),
            SampleGames.round(0, 125, 25, 50, 50, payooOne = 1),
        ),
        listOf(SampleGames.round(130, 20, 40, 30, 30), SampleGames.round(45, 55, 50, 50, 50, bets = mapOf(0 to 10))),
    ).mapIndexed { index, rounds ->
        val date = at("2026-11-1${index}T21:00")
        SampleGames.game(rounds, id = index + 1L)
            .copy(lastActivityAt = date, finish = PapayooFinishState(date, manual = true))
    }

    private val skyjo = listOf(
        SkyjoGames.skyjobar().copy(
            lastActivityAt = at("2026-11-28T22:00"),
            finish = SkyjoFinishState(at("2026-11-28T22:00"), manual = true),
        ),
        SkyjoGames.game(
            SkyjoGameMode.CLASSIC.settings,
            SkyjoGames.round(-3, 12, 15, 9),
            SkyjoGames.round(44, 12, 8, 21),
        )
            .copy(
                id = 2,
                lastActivityAt = at("2026-12-25T22:40"),
                finish = SkyjoFinishState(at("2026-12-25T22:40"), manual = true),
            ),
        SkyjoGames.survival().copy(id = 3, lastActivityAt = now),
    )

    private val camille = playerRows(SampleGames.players.take(1), mapOf(SampleGames.ids[0] to 6)).single()

    private fun state(selected: PlayableGame? = null) = PlayerStatsUiMapper.map(
        player = camille,
        stats = listOf(
            GameStatsUi.Papayoo(PapayooPlayerStats.of(camille.id, papayoo)),
            GameStatsUi.Skyjo(SkyjoPlayerStats.of(camille.id, skyjo)),
        ),
        selectedKey = selected?.key,
        now = now,
    )

    @Composable
    private fun Stats(state: PlayerStatsUiState, open: PlayableGame? = null) = PlayerStatsScreen(
        state = state,
        onBack = {},
        onEdit = {},
        onSelect = {},
        onOpenAchievements = {},
        onNewGame = {},
        initiallyOpen = open,
    )

    @Test
    fun allGames() = capture("stats_all") { Stats(state()) }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w411dp-h1700dp-xhdpi")
    fun openCardDark() = capture("stats_all_open_dark", darkTheme = true) { Stats(state(), PlayableGame.PAPAYOO) }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1300dp-xhdpi")
    fun oneGameSmallPhone() = capture("stats_skyjo") { Stats(state(PlayableGame.SKYJO)) }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h1300dp-xhdpi")
    fun oneGameEnglish() = capture("stats_papayoo_en") { Stats(state(PlayableGame.PAPAYOO)) }

    /** Papayoos donnés et vengeances, sur les seules manches jouées avec la variante. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1300dp-xhdpi")
    fun revenges() = capture("stats_papayoo_revenge") {
        val revenge = SampleGames.revengeGame(3 to 0, 0 to 3, 1 to 0, 0 to 2).copy(id = 9, lastActivityAt = now)
        val stats = GameStatsUi.Papayoo(PapayooPlayerStats.of(camille.id, papayoo + revenge))
        val skyjoStats = GameStatsUi.Skyjo(SkyjoPlayerStats.of(camille.id, skyjo))
        Stats(
            PlayerStatsUiMapper.map(
                camille,
                listOf(stats, skyjoStats),
                selectedKey = PlayableGame.PAPAYOO.key,
                now = now,
            ),
        )
    }

    /** Un compteur joué parmi les jeux, sans répartition des manches. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1300dp-xhdpi")
    fun oneCounterSmallPhone() = capture("stats_counter_small") {
        val belote = CounterGames
            .game(CounterGames.round(162, 90, 0), CounterGames.round(-20, 80, 250), CounterGames.round(300, 0, 10))
            .copy(lastActivityAt = now, finish = CounterFinishState(now, manual = true))
        val counter = ShownCounter.of(CounterGames.belote)
        val stats = listOf(
            GameStatsUi.Papayoo(PapayooPlayerStats.of(camille.id, papayoo)),
            GameStatsUi.Skyjo(SkyjoPlayerStats.of(camille.id, skyjo)),
            GameStatsUi.Counter(counter, CounterPlayerStats.of(camille.id, listOf(belote), belote.counter.order)),
        )
        Stats(PlayerStatsUiMapper.map(camille, stats, selectedKey = counter.key, now = now))
    }

    /** Mises, bonus et tranches sous zéro. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1300dp-xhdpi")
    fun skullKingSmallPhone() = capture("stats_skull_king_small") {
        val game = SkullKingSampleGames.game(SkullKingSampleGames.tenRounds)
            .copy(lastActivityAt = now, finish = SkullKingFinishState(now, manual = false))
        val julie = playerRows(SampleGames.players.drop(2).take(1), mapOf(SampleGames.ids[2] to 1)).single()
        val stats = listOf(
            GameStatsUi.Papayoo(PapayooPlayerStats.of(julie.id, papayoo)),
            GameStatsUi.Skyjo(SkyjoPlayerStats.of(julie.id, skyjo)),
            GameStatsUi.SkullKing(SkullKingPlayerStats.of(julie.id, listOf(game))),
        )
        Stats(PlayerStatsUiMapper.map(julie, stats, selectedKey = PlayableGame.SKULL_KING.key, now = now))
    }

    private fun compared(selected: PlayableGame?, playerCount: Int): CompareStatsUiState {
        val players = playerRows(SampleGames.players.take(playerCount), emptyMap())
        val stats = players.map {
            it to listOf(
                GameStatsUi.Papayoo(PapayooPlayerStats.of(it.id, papayoo)),
                GameStatsUi.Skyjo(SkyjoPlayerStats.of(it.id, skyjo)),
            )
        }
        return CompareStatsUiMapper.map(stats, selected?.key)
    }

    @Composable
    private fun Compare(state: CompareStatsUiState) {
        CompareStatsScreen(state, onBack = {}, onSelect = {}, onOpenPlayer = {})
    }

    @Test
    fun compareOneGame() = capture("stats_players_of_game") { Compare(compared(PlayableGame.PAPAYOO, playerCount = 5)) }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h1000dp-xhdpi")
    fun compareAllGamesSmallPhone() = capture("stats_players_of_game_all_dark", darkTheme = true) {
        Compare(compared(selected = null, playerCount = 5))
    }

    @Test
    fun noGame() = capture("stats_empty") {
        val games = listOf(PlayableGame.PAPAYOO, PlayableGame.SKYJO)
        Stats(PlayerStatsUiState(loading = false, player = camille.copy(gamesPlayed = 0), choices = games))
    }

    /** Une seule partie, en cours : pas encore de victoire ni de place. */
    @Test
    fun noFinishedGame() = capture("stats_no_finished_game") {
        val papayooStats = GameStatsUi.Papayoo(PapayooPlayerStats.of(camille.id, emptyList()))
        val stats = GameStatsUi.Skyjo(SkyjoPlayerStats.of(camille.id, skyjo.takeLast(1)))
        Stats(
            PlayerStatsUiMapper.map(
                camille.copy(gamesPlayed = 1),
                listOf(papayooStats, stats),
                selectedKey = null,
                now = now,
            ),
        )
    }
}
