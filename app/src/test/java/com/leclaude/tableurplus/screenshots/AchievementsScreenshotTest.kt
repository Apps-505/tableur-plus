package com.leclaude.tableurplus.screenshots

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.domain.achievements.PlayerAchievements
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.feature.achievements.AchievementSheet
import com.leclaude.tableurplus.feature.achievements.AchievementsScreen
import com.leclaude.tableurplus.feature.achievements.AchievementsUi
import com.leclaude.tableurplus.feature.achievements.AchievementsUiState
import com.leclaude.tableurplus.feature.achievements.GameAchievementsViewModel
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameActions
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameScreen
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiMapper
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiState
import com.leclaude.tableurplus.feature.players.playerRows
import com.leclaude.tableurplus.feature.skullking.game.SkullKingGameActions
import com.leclaude.tableurplus.feature.skullking.game.SkullKingGameScreen
import com.leclaude.tableurplus.feature.skullking.game.SkullKingGameUiMapper
import com.leclaude.tableurplus.feature.skullking.game.SkullKingGameUiState
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameActions
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameScreen
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameUiMapper
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameUiState
import com.leclaude.tableurplus.feature.stats.GameStatsUi
import com.leclaude.tableurplus.feature.stats.PlayerStatsScreen
import com.leclaude.tableurplus.feature.stats.PlayerStatsUiMapper
import com.leclaude.tableurplus.testing.AchievementSamples
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.testing.savedGames
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Succès : page d'un joueur, volet, carte des statistiques et partie terminée. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w360dp-h1100dp-xhdpi")
class AchievementsScreenshotTest : ScreenshotTest() {

    private val camille = playerRows(SampleGames.players.take(1), emptyMap()).single()
    private val now = AchievementSamples.end(number = 14)

    private fun achievements(games: List<SavedGame> = AchievementSamples.all) =
        AchievementsUi.of(PlayerAchievements.of(camille.id, games))

    @Composable
    private fun Page(games: List<SavedGame>) = AchievementsScreen(
        AchievementsUiState(loading = false, now = now, player = camille, achievements = achievements(games)),
        onBack = {},
        onNewGame = {},
        onOpen = {},
    )

    @Composable
    private fun Sheet(achievement: Achievement, games: List<SavedGame> = AchievementSamples.all) = AchievementSheet(
        achievements(games).groups.flatMap { it.achievements }.single { it.achievement == achievement },
        now,
    )

    @Test
    fun page() = capture("achievements") { Page(AchievementSamples.all) }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h1100dp-xhdpi")
    fun pageEnglishDark() = capture("achievements_en_dark", darkTheme = true) { Page(AchievementSamples.all) }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1400dp-xhdpi")
    fun nothingEarned() = capture("achievements_none") { Page(emptyList()) }

    @Test
    fun steps() = capture("achievement_steps") { Sheet(Achievement.CROWNS) }

    @Test
    fun earned() = capture("achievement_earned") { Sheet(Achievement.SWEEP) }

    @Test
    fun locked() = capture("achievement_locked_dark", darkTheme = true) { Sheet(Achievement.COMEBACK) }

    @Test
    fun statsCard() = capture("achievements_stats") {
        val stats = GameStatsUi.ofAll(camille.id, AchievementSamples.all)
        val state = PlayerStatsUiMapper.map(camille.copy(gamesPlayed = 13), stats, selectedKey = null, now = now)
        PlayerStatsScreen(state.copy(achievements = achievements()), {}, {}, {}, {}, {})
    }

    private fun earned(gameId: Long) =
        GameAchievementsViewModel.earned(gameId, AchievementSamples.all, SampleGames.players)

    /** Plus de deux succès pour le gagnant : « +2 » dans sa ligne. */
    @Test
    fun finishedSkyjo() = capture("skyjo_game_achievements") {
        val game = SkyjoGameUiMapper.map(AchievementSamples.won, SampleGames.players)
        SkyjoGameScreen(
            SkyjoGameUiState(loading = false, game = game),
            SkyjoGameActions(),
            earned = earned(game.gameId),
        )
    }

    @Test
    fun finishedPapayoo() = capture("papayoo_game_achievements_dark", darkTheme = true) {
        val game = PapayooGameUiMapper.map(AchievementSamples.papayoo, SampleGames.players)
        PapayooGameScreen(
            PapayooGameUiState(loading = false, game = game),
            PapayooGameActions(),
            earned = earned(game.gameId),
        )
    }

    /** Pactole de Paul et Naufrage de Julie, dans la partie entière de REGLES.md. */
    @Test
    fun finishedSkullKing() = capture("skull_king_game_achievements") {
        val saved = SkullKingSampleGames.game(SkullKingSampleGames.tenRounds)
            .copy(finish = SkullKingFinishState(at = 1_766_200_000_000, manual = false))
        SkullKingGameScreen(
            SkullKingGameUiState(loading = false, SkullKingGameUiMapper.map(saved, SampleGames.players)),
            SkullKingGameActions(),
            earned = GameAchievementsViewModel.earned(
                saved.id,
                savedGames(skullKing = listOf(saved)),
                SampleGames.players,
            ),
        )
    }
}
