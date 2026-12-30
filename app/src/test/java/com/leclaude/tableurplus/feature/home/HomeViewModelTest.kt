package com.leclaude.tableurplus.feature.home

import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSeriesRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.savedGames
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `the home screen brings together the games of both kinds`() = runTest {
        val papayoo = listOf(SampleGames.game(listOf(SampleGames.round(50, 50, 50, 50, 50)), id = 1))
        val skyjo =
            listOf(SkyjoGames.game(SkyjoGameMode.CLASSIC.settings, SkyjoGames.round(5, 10, 15, 20)).copy(id = 2))
        val viewModel = HomeViewModel(
            DefaultAllGamesRepository(
                FakePapayooRepository(papayoo),
                FakeSkyjoRepository(skyjo),
                FakeCounterRepository(),
                FakeSkullKingRepository(),
            ),
            FakePlayerRepository(SampleGames.players),
            FakeSeriesRepository(),
            TimeSource { NOW },
        )
        val shown = viewModel.uiState.first { it != HomeUiState() }
        assertEquals(HomeUiMapper.map(savedGames(papayoo, skyjo), SampleGames.players, NOW, emptyList()), shown)
    }

    private companion object {
        const val NOW = 1_766_000_000_000
    }
}
