package com.leclaude.tableurplus.feature.achievements

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.testing.AchievementSamples
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class AchievementsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val players = FakePlayerRepository(SampleGames.players)

    private fun TestScope.viewModel(player: Int = 0): AchievementsViewModel {
        val games = DefaultAllGamesRepository(
            FakePapayooRepository(initialGames = listOf(AchievementSamples.papayoo)),
            FakeSkyjoRepository(listOf(AchievementSamples.lost, AchievementSamples.won) + AchievementSamples.streak),
            FakeCounterRepository(),
            FakeSkullKingRepository(),
        )
        val handle = SavedStateHandle(mapOf(AchievementsViewModel.PLAYER_ID to SampleGames.ids[player].value))
        val viewModel = AchievementsViewModel(handle, players, games) { NOW }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `every achievement is in the group of its game`() = runTest {
        val state = viewModel().uiState.value
        assertEquals("Camille", state.player?.name)
        assertEquals(NOW, state.now)
        // Aucun groupe « Compteurs » : ils n'ont pas de succès propre.
        assertEquals(
            listOf(null, PlayableGame.PAPAYOO, PlayableGame.SKYJO, PlayableGame.SKULL_KING),
            state.achievements.groups.map { it.game },
        )
        state.achievements.groups.forEach { group ->
            assertEquals(setOf(group.game?.type), group.achievements.map { it.achievement.game }.toSet())
        }
        assertEquals(Achievement.entries.size, state.achievements.total)
    }

    @Test
    fun `earned steps keep their dates and the count goes on`() = runTest {
        val achievements = viewModel().uiState.value.achievements
        val crowns = achievements.groups.first().achievements.single { it.achievement == Achievement.CROWNS }
        // Première victoire à la partie 2, dixième à la partie 11.
        assertEquals(listOf(2, 11).map(AchievementSamples::end), crowns.dates)
        assertEquals(2, crowns.step)
        assertEquals(12, crowns.count)
        assertEquals(listOf(6, 1, 2, 0), achievements.groups.map { it.earned })
        assertEquals(9, achievements.earned)
    }

    @Test
    fun `the latest ones come first, each one once`() = runTest {
        assertEquals(
            listOf(
                Achievement.CROWNS,
                Achievement.REGULAR,
                Achievement.HAT_TRICK,
                Achievement.SWEEP,
                Achievement.VERSATILE,
            ),
            viewModel().uiState.value.achievements.latest.map { it.achievement },
        )
    }

    @Test
    fun `a player who earned nothing sees every achievement locked`() = runTest {
        val achievements = viewModel(player = 4).uiState.value.achievements
        assertEquals(0, achievements.latest.size)
        assertEquals(0, achievements.earned)
        assertEquals(Achievement.entries.size, achievements.total)
    }

    @Test
    fun `a deleted player leaves an empty screen`() = runTest {
        val viewModel = viewModel()
        players.players.value = emptyList()
        assertFalse(viewModel.uiState.value.loading)
        assertNull(viewModel.uiState.value.player)
    }

    private companion object {
        const val NOW = 10L
    }
}
