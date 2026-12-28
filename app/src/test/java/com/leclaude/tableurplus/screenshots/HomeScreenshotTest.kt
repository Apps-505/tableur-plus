package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.core.PlatformNotice
import com.leclaude.tableurplus.domain.backup.BackupReminder
import com.leclaude.tableurplus.feature.backup.BackupUiState
import com.leclaude.tableurplus.feature.gamelist.GameListItem
import com.leclaude.tableurplus.feature.gamelist.GameSettingsUi
import com.leclaude.tableurplus.feature.gamelist.LeaderUi
import com.leclaude.tableurplus.feature.home.CurrentGameUi
import com.leclaude.tableurplus.feature.home.FinishedGameUi
import com.leclaude.tableurplus.feature.home.HomeActions
import com.leclaude.tableurplus.feature.home.HomePlayerUi
import com.leclaude.tableurplus.feature.home.HomeScreen
import com.leclaude.tableurplus.feature.home.HomeUiMapper
import com.leclaude.tableurplus.feature.home.HomeUiState
import com.leclaude.tableurplus.feature.platform.UpdateBanner
import com.leclaude.tableurplus.feature.series.SeriesPlaceUi
import com.leclaude.tableurplus.feature.startup.DatabaseErrorScreen
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.savedGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.navigation.BottomBar
import com.leclaude.tableurplus.ui.navigation.TopLevel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.Int
import kotlin.Long

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class HomeScreenshotTest : ScreenshotTest() {

    private fun at(date: String) = LocalDateTime.parse(date).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun player(name: String, colorIndex: Int, total: Int, badge: Int? = null) =
        HomePlayerUi(name, colorIndex, total, total / 350f, badge)

    private fun recent(
        id: Long,
        date: String,
        finished: Boolean,
        vararg leaders: LeaderUi,
        game: PlayableGame = PlayableGame.PAPAYOO,
    ) = GameListItem(game, id, leaders.toList(), finished, 5, if (leaders.isEmpty()) 0 else 7, at(date))

    private val state = HomeUiState(
        loading = false,
        now = at("2026-12-26T18:00"),
        currentGame = CurrentGameUi(
            game = PlayableGame.PAPAYOO,
            gameId = 1,
            players = listOf(
                player("Camille", 0, 118, 2),
                player("Hugo", 4, 0, 1),
                player("Inès", 5, 288),
                player("Léa", 2, 196, 3),
                player("Maximilien-Alexandre", 1, 340),
            ),
            savedAt = at("2026-12-26T14:05"),
            settings = GameSettingsUi.Papayoo(350, emptyList()),
            series = listOf(SeriesPlaceUi(1, "Réveillon", 3)),
        ),
        recentGames = listOf(
            recent(2, "2026-12-25T22:40", true, LeaderUi("Paul", 1), game = PlayableGame.SKYJO),
            recent(3, "2026-12-22T21:15", false, LeaderUi("Camille", 0)),
            recent(4, "2026-12-12T20:00", true, LeaderUi("Inès", 2), LeaderUi("Sam", 3)),
        ),
    )

    /** Dernière partie terminée. */
    private val finishedState = state.copy(
        currentGame = null,
        finishedGame = FinishedGameUi(
            item = recent(1, "2026-12-26T14:05", true, LeaderUi("Hugo", 4)),
            settings = GameSettingsUi.Papayoo(350, emptyList()),
            series = listOf(SeriesPlaceUi(1, "Réveillon", 3)),
        ),
        recentGames = listOf(
            recent(3, "2026-12-25T22:40", false, LeaderUi("Camille", 0), game = PlayableGame.SKYJO),
            recent(2, "2026-12-22T21:15", true, LeaderUi("Paul", 1)),
            recent(4, "2026-12-12T20:00", true, LeaderUi("Inès", 2), LeaderUi("Sam", 3)),
        ),
    )

    @Composable
    private fun Home(
        state: HomeUiState,
        backup: BackupUiState = BackupUiState(),
        notices: Set<PlatformNotice> = emptySet(),
    ) = Column {
        Box(Modifier.weight(1f)) { HomeScreen(state, HomeActions(), backup = backup, notices = notices) }
        BottomBar(TopLevel.HOME, onSelect = {})
    }

    @Test
    fun currentGame() = capture("home") { Home(state) }

    @Test
    fun currentGameDark() = capture("home_dark", darkTheme = true) { Home(state) }

    @Test
    fun skyjo() = capture("home_skyjo") {
        val games = listOf(SkyjoGames.skyjobar())
        val home = HomeUiMapper.map(savedGames(skyjo = games), SampleGames.players, now = games.single().createdAt)
        Home(home.copy(recentGames = state.recentGames))
    }

    /** Huit joueurs : seules les parties qui tiennent sans défiler sont listées. */
    @Test
    fun eightPlayers() = capture("home_8_players") {
        val more = listOf(player("Paul", 3, 96), player("Sam", 6, 150), player("Zoé", 7, 210))
        val current = state.currentGame!!
        Home(state.copy(currentGame = current.copy(players = current.players + more)))
    }

    /** Petit téléphone : la partie en cours et « Nouvelle partie » défilent, sans liste. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h640dp-xhdpi")
    fun smallPhone() = capture("home_small") { Home(state) }

    /** Version web : la base du navigateur ne s'ouvre pas. */
    @Test
    fun databaseError() = capture("database_error") { DatabaseErrorScreen(onRetry = {}) }

    @Test
    fun recentGames() = capture("home_recent") { Home(finishedState) }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h891dp-xxhdpi")
    fun recentGamesEnglish() = capture("home_recent_en") { Home(finishedState) }

    /** Petit téléphone, trois gagnants : la partie en cours reste dans la liste. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h640dp-xhdpi")
    fun finishedSmallPhone() = capture("home_finished_small") {
        val winners = arrayOf(LeaderUi("Camille", 0), LeaderUi("Hugo", 4), LeaderUi("Maximilien-Alexandre", 1))
        val game = finishedState.finishedGame!!.copy(item = recent(1, "2026-12-26T14:05", true, *winners))
        Home(finishedState.copy(finishedGame = game))
    }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun finishedDark() = capture("home_finished_dark", darkTheme = true) { Home(finishedState) }

    @Test
    fun noGame() = capture("home_empty") { Home(HomeUiState(loading = false)) }

    @Test
    fun restoreOffer() = capture("home_restore") {
        Home(HomeUiState(loading = false), BackupUiState(restoreOffer = true))
    }

    @Test
    fun install() = capture("home_install") {
        Home(finishedState, notices = setOf(PlatformNotice.INSTALL, PlatformNotice.STORAGE))
    }

    /** Premier lancement : l'installation d'abord, la restauration ensuite. */
    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h640dp-xhdpi")
    fun installFirst() = capture("home_install_empty_en") {
        Home(HomeUiState(loading = false), BackupUiState(restoreOffer = true), setOf(PlatformNotice.INSTALL))
    }

    @Test
    fun storage() = capture("home_storage") {
        Home(finishedState, notices = setOf(PlatformNotice.STORAGE))
    }

    @Test
    fun update() = capture("home_update") {
        Column {
            UpdateBanner(onReload = {}, onClose = {})
            Home(finishedState)
        }
    }

    @Test
    fun backupReminder() = capture("home_reminder") {
        Home(finishedState, BackupUiState(reminder = BackupReminder.Reminder(35)))
    }
}
