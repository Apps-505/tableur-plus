package com.leclaude.tableurplus.feature.series

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSeriesRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.assertReported
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SeriesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val games = listOf(
        game(1, SkyjoGames.round(4, 25, 31, 18)),
        // Sam n'y joue pas.
        game(2, SkyjoRoundInput(ids.take(3).zip(listOf(30, 12, 9)).toMap(), ids[2]), playerCount = 3),
        game(3, SkyjoGames.round(20, 17, 14, 11, closer = 3)).copy(finish = null),
        game(4, SkyjoGames.round(1, 2, 3, 4)),
    )
    private val repository = FakeSeriesRepository(
        listOf(
            Series(1, PlayedGame(GameType.SKYJO), "Réveillon", setOf(1, 2, 3)),
            Series(2, PlayedGame(GameType.SKYJO), "Vacances", setOf(4)),
        ),
    )

    private val errors = ActionErrors()

    private fun game(id: Long, round: SkyjoRoundInput, playerCount: Int = 4) =
        SkyjoGames.game(SkyjoGameMode.CLASSIC.settings, round, playerCount = playerCount)
            .copy(id = id, createdAt = id, lastActivityAt = id, finish = SkyjoFinishState(at = id, manual = true))

    private fun TestScope.viewModel(): SeriesViewModel {
        val viewModel = SeriesViewModel(
            SavedStateHandle(mapOf(SeriesViewModel.SERIES_ID to 1L)),
            DefaultAllGamesRepository(
                FakePapayooRepository(),
                FakeSkyjoRepository(games),
                FakeCounterRepository(),
                FakeSkullKingRepository(),
            ),
            FakePlayerRepository(SampleGames.players),
            repository,
            errors,
        ) { 9 }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private val SeriesViewModel.series get() = checkNotNull(uiState.value.series)

    @Test
    fun `the table has a column per finished game and leaves out who missed one`() = runTest {
        val table = viewModel().series.table
        assertEquals(listOf(1, 2), table.columns)
        assertTrue(table.running)
        assertEquals(listOf("Camille", "Paul", "Julie"), table.ranking.map { it.name })
        assertEquals(listOf(34, 37, 40), table.ranking.map { it.total })
        assertEquals(17.0, table.ranking.first().average)
        assertEquals(listOf(true, false), table.ranking.first().cells.map { it.winner })
        val absent = table.absent.single()
        assertEquals(listOf("Sam", 18, 1, null), listOf(absent.name, absent.total, absent.gamesPlayed, absent.place))
    }

    @Test
    fun `games already played are added, then removed`() = runTest {
        val viewModel = viewModel()
        assertEquals(listOf(3, 2, 1), viewModel.series.games.map { it.number })
        assertEquals(listOf(4L), viewModel.series.others.map { it.gameId })
        viewModel.showPicker(true)
        viewModel.togglePicked(4)
        assertEquals(setOf(4L), viewModel.uiState.value.picked)
        viewModel.addPicked()
        assertNull(viewModel.uiState.value.picked)
        assertEquals(4, viewModel.series.games.size)
        viewModel.removeGame(4)
        assertEquals(3, viewModel.series.games.size)
    }

    @Test
    fun `a failed action is reported and changes nothing`() = runTest {
        val viewModel = viewModel()
        val before = repository.series.value
        repository.failing = true
        viewModel.removeGame(1)
        errors.assertReported()
        viewModel.delete()
        errors.assertReported()
        viewModel.showRename(true)
        viewModel.rename("Noël")
        assertEquals(NameError.NotSaved, viewModel.uiState.value.nameError)
        assertTrue(viewModel.uiState.value.renaming)
        assertEquals(before, repository.series.value)
    }

    @Test
    fun `a refused name keeps the dialog open`() = runTest {
        val viewModel = viewModel()
        viewModel.showRename(true)
        viewModel.rename("Vacances")
        assertEquals(NameError.Taken("Vacances"), viewModel.uiState.value.nameError)
        viewModel.rename("Noël")
        assertFalse(viewModel.uiState.value.renaming)
        assertEquals("Noël", viewModel.series.name)
    }

    @Test
    fun `the screen closes when the series is deleted`() = runTest {
        val viewModel = viewModel()
        assertFalse(viewModel.uiState.value.closed)
        viewModel.delete()
        assertTrue(viewModel.uiState.value.closed)
        assertEquals(listOf("Vacances"), repository.series.value.map { it.name })
    }

    @Test
    fun `an open game shows its place in each series`() = runTest {
        val viewModel = GameSeriesViewModel(
            SavedStateHandle(mapOf(GameSeriesViewModel.GAME_ID to 2L)),
            DefaultAllGamesRepository(
                FakePapayooRepository(),
                FakeSkyjoRepository(games),
                FakeCounterRepository(),
                FakeSkullKingRepository(),
            ),
            repository,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.places.collect {} }
        assertEquals(listOf(SeriesPlaceUi(1, "Réveillon", 2)), viewModel.places.value)
    }
}
