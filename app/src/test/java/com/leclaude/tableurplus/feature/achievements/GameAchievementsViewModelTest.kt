package com.leclaude.tableurplus.feature.achievements

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange
import com.leclaude.tableurplus.testing.AchievementSamples
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class GameAchievementsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun TestScope.earned(gameId: Long, finished: Boolean = true): List<EarnedAchievementUi> {
        val won = AchievementSamples.won.let { if (finished) it else it.copy(finish = null) }
        val viewModel = GameAchievementsViewModel(
            SavedStateHandle(mapOf(GameAchievementsViewModel.GAME_ID to gameId)),
            DefaultAllGamesRepository(
                FakePapayooRepository(initialGames = listOf(AchievementSamples.papayoo)),
                FakeSkyjoRepository(listOf(AchievementSamples.lost, won)),
                FakeCounterRepository(),
                FakeSkullKingRepository(),
            ),
            FakePlayerRepository(SampleGames.players),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.earned.collect {} }
        return viewModel.earned.value
    }

    private fun List<EarnedAchievementUi>.lines() = map { "${it.name} ${it.achievement} ${it.step}" }

    @Test
    fun `a finished game lists what it unlocked, the winner first`() = runTest {
        assertEquals(
            listOf("Camille CROWNS 1", "Camille BUZZER_BEATER 1", "Camille GUESS_WHO 1", "Camille COLD_BLOOD 1") +
                "Julie COLD_BLOOD 1",
            earned(gameId = 2).lines(),
        )
        assertEquals(listOf(0, 0, 0, 0, 2), earned(gameId = 2).map { it.colorIndex })
    }

    @Test
    fun `achievements of other games are not repeated`() = runTest {
        // Camille y gagne ces deux-là ; Couronnes et Sang-froid viennent d'une autre partie.
        assertEquals(listOf("Camille VERSATILE 1", "Camille SWEEP 1"), earned(gameId = 3).lines())
    }

    @Test
    fun `a game in progress unlocks nothing yet`() = runTest {
        assertEquals(emptyList(), earned(gameId = 2, finished = false))
        assertEquals(emptyList(), earned(gameId = 99))
    }

    @Test
    fun `whoever left is after the players still there`() {
        val ids = SampleGames.ids
        val settings = SkyjoGameMode.CLASSIC.settings
        val game = SkyjoGames.game(settings, SkyjoGames.round(-1, 5, 9, 12), SkyjoGames.round(0, 5, 9, 12, closer = 1))
            .let { game ->
                val without = game.records[1].let { it.copy(input = it.input.copy(scores = it.input.scores - ids[0])) }
                game.copy(
                    records = listOf(game.records[0], without),
                    changes = listOf(SkyjoSetupChange(2, SkyjoGameSetup(ids.subList(1, 4), settings))),
                    finish = SkyjoFinishState(1, manual = true),
                )
            }
        val earned = GameAchievementsViewModel.earned(1, listOf(SavedGame.Skyjo(game)), SampleGames.players)
        assertEquals(listOf("Paul CROWNS 1", "Camille COLD_BLOOD 1"), earned.lines())
    }

    @Test
    fun `only the highest step shows when a game unlocks two`() {
        // Neuf victoires en copies : la dixième partie donne Couronnes en bronze et en argent.
        val copies = AchievementSamples.streak.dropLast(1).map { it.copy(sourceGameId = 99) }
        val last = AchievementSamples.streak.last()
        val games = (copies + last).map(SavedGame::Skyjo)
        val crowns = GameAchievementsViewModel.earned(last.id, games, SampleGames.players)
            .filter { it.achievement == Achievement.CROWNS }
        assertEquals(listOf("Camille CROWNS 2"), crowns.lines())
    }
}
