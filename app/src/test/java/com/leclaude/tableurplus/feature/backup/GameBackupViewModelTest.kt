package com.leclaude.tableurplus.feature.backup

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.backup.BackupSettings
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.testing.FakeBackupFileStore
import com.leclaude.tableurplus.testing.FakeBackupRepository
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakeSettingsRepository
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
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class GameBackupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val papayoo = SampleGames.game(emptyList(), id = 1).copy(finish = PapayooFinishState(END, manual = true))
    private val skyjo = SkyjoGames.skyjobar().copy(id = 2)

    private fun TestScope.viewModel(
        gameId: Long,
        settings: FakeSettingsRepository = FakeSettingsRepository(),
        files: FakeBackupFileStore = FakeBackupFileStore(canAutoSave = false),
    ): GameBackupViewModel {
        val finished = skyjo.copy(id = 3, finish = SkyjoFinishState(END, manual = true))
        val viewModel = GameBackupViewModel(
            SavedStateHandle(mapOf(GameBackupViewModel.GAME_ID to gameId)),
            DefaultAllGamesRepository(
                FakePapayooRepository(initialGames = listOf(papayoo)),
                FakeSkyjoRepository(listOf(skyjo, finished)),
                FakeCounterRepository(),
                FakeSkullKingRepository(),
            ),
            settings,
            BackupExporter(FakeBackupRepository(), settings, files) { NOW },
        ) { NOW }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `a finished game offers a backup, then confirms it`() = runTest {
        listOf(1L, 3L).forEach { gameId ->
            val vm = viewModel(gameId)
            assertEquals(GameBackupUiState(NOW, lastBackupAt = null), vm.uiState.value)
            vm.saveTo("download")
            assertEquals(GameBackupUiState(NOW, lastBackupAt = NOW, saved = true), vm.uiState.value)
        }
    }

    @Test
    fun `a failed backup is reported and can be tried again`() = runTest {
        val files = FakeBackupFileStore(canAutoSave = false).apply { refused += "full" }
        val vm = viewModel(1, files = files)
        vm.saveTo("full")
        assertEquals(GameBackupUiState(NOW, lastBackupAt = null, failed = true), vm.uiState.value)
        vm.saveTo("download")
        assertEquals(true, vm.uiState.value?.saved)
    }

    @Test
    fun `nothing is offered for a running game, a saved one, or with the automatic backup`() = runTest {
        assertNull(viewModel(2).uiState.value)
        assertNull(viewModel(1, FakeSettingsRepository(BackupSettings(lastBackupAt = END + 1))).uiState.value)
        assertNull(viewModel(1, files = FakeBackupFileStore()).uiState.value)
    }

    private companion object {
        const val END = 1_800_000_000_000
        const val NOW = END + 1_000
    }
}
