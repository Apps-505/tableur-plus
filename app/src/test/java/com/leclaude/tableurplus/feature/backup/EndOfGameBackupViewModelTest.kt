package com.leclaude.tableurplus.feature.backup

import com.leclaude.tableurplus.core.ActionErrors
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EndOfGameBackupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val papayoo = FakePapayooRepository(initialGames = listOf(SampleGames.game(emptyList(), id = 1)))
    private val skyjo = FakeSkyjoRepository(listOf(SkyjoGames.skyjobar().copy(id = 2)))
    private val files = FakeBackupFileStore()

    private fun viewModel(settings: FakeSettingsRepository) = EndOfGameBackupViewModel(
        DefaultAllGamesRepository(papayoo, skyjo, FakeCounterRepository(), FakeSkullKingRepository()),
        settings,
        BackupExporter(FakeBackupRepository(), settings, files) { 42L },
        ActionErrors(),
    )

    private fun finishPapayoo() = papayoo.games.update { games ->
        games.map { it.copy(finish = PapayooFinishState(1, manual = false)) }
    }

    private suspend fun finishSkyjo() = skyjo.finishGame(2)

    @Test
    fun `the file is asked at the first end of game, then rewritten`() = runTest {
        val settings = FakeSettingsRepository()
        val vm = viewModel(settings)
        assertNull(vm.uiState.value.prompt)
        finishPapayoo()
        assertEquals(EndOfGamePrompt.CHOOSE_FILE, vm.uiState.value.prompt)

        vm.onAutoFile("auto")
        assertNull(vm.uiState.value.prompt)
        assertEquals(BackupSettings("auto", autoBackupAt = 42, lastBackupAt = 42), settings.backup.value)
        assertTrue(vm.uiState.value.saved)
        vm.savedShown()

        finishSkyjo()
        assertNull(vm.uiState.value.prompt)
        assertEquals(listOf("auto", "auto"), files.written.map { it.first })
        assertTrue(vm.uiState.value.saved)
    }

    @Test
    fun `later asks again at the next end of game`() = runTest {
        val vm = viewModel(FakeSettingsRepository())
        finishPapayoo()
        vm.dismiss()
        assertNull(vm.uiState.value.prompt)
        finishSkyjo()
        assertEquals(EndOfGamePrompt.CHOOSE_FILE, vm.uiState.value.prompt)
    }

    @Test
    fun `a failed write offers to choose another file`() = runTest {
        val settings = FakeSettingsRepository(BackupSettings(autoBackupUri = "auto"))
        val vm = viewModel(settings)
        files.refused += "auto"
        finishPapayoo()
        assertEquals(EndOfGamePrompt.FAILED, vm.uiState.value.prompt)
        assertFalse(vm.uiState.value.saved)
        vm.onAutoFile("other")
        assertEquals("other", settings.backup.value.autoBackupUri)
        assertEquals("other", files.written.single().first)
    }

    @Test
    fun `a browser that lost its permission asks for it, then writes`() = runTest {
        val vm = viewModel(FakeSettingsRepository(BackupSettings(autoBackupUri = "auto")))
        files.locked += "auto"
        finishPapayoo()
        assertEquals(EndOfGamePrompt.PERMISSION, vm.uiState.value.prompt)
        vm.onPermission(granted = false)
        assertNull(vm.uiState.value.prompt)
        assertTrue(files.written.isEmpty())

        files.locked.clear()
        vm.onPermission(granted = true)
        assertEquals("auto", files.written.single().first)
        assertTrue(vm.uiState.value.saved)
    }

    @Test
    fun `without automatic backup, nothing is asked at the end of a game`() = runTest {
        val settings = FakeSettingsRepository()
        val manual = FakeBackupFileStore(canAutoSave = false)
        val exporter = BackupExporter(FakeBackupRepository(), settings, manual) { 42L }
        val vm = EndOfGameBackupViewModel(
            DefaultAllGamesRepository(papayoo, skyjo, FakeCounterRepository(), FakeSkullKingRepository()),
            settings,
            exporter,
            ActionErrors(),
        )
        finishPapayoo()
        assertNull(vm.uiState.value.prompt)
        assertTrue(manual.written.isEmpty())
    }

    @Test
    fun `an imported finished game or another change is not an end of game`() = runTest {
        viewModel(FakeSettingsRepository(BackupSettings(autoBackupUri = "auto")))
        skyjo.games.update { it + it.single().copy(id = 3, finish = SkyjoFinishState(1, manual = true)) }
        papayoo.games.update { games -> games.map { it.copy(lastActivityAt = it.createdAt + 1) } }
        assertTrue(files.written.isEmpty())
    }
}
