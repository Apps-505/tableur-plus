package com.leclaude.tableurplus.feature.backup

import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.data.backup.BackupMapper
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.backup.BackupError
import com.leclaude.tableurplus.domain.backup.BackupReminder
import com.leclaude.tableurplus.domain.backup.BackupSettings
import com.leclaude.tableurplus.domain.backup.ImportMode
import com.leclaude.tableurplus.domain.backup.ImportResult
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.testing.FakeBackupFileStore
import com.leclaude.tableurplus.testing.FakeBackupRepository
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSettingsRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.savedGames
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()

    private val game = SkyjoGames.skyjobar()
    private val fileText = BackupMapper.encode(SampleGames.players, savedGames(skyjo = listOf(game)), exportedAt = 1)
    private val settings = FakeSettingsRepository()
    private var files = FakeBackupFileStore(mapOf("file" to fileText, "bad" to "?"))

    private fun TestScope.viewModel(
        backups: FakeBackupRepository = FakeBackupRepository(),
        players: List<Player> = SampleGames.players,
    ): BackupViewModel {
        val viewModel = BackupViewModel(
            allGamesRepository = DefaultAllGamesRepository(
                FakePapayooRepository(),
                FakeSkyjoRepository(if (players.isEmpty()) emptyList() else listOf(game)),
                FakeCounterRepository(),
                FakeSkullKingRepository(),
            ),
            playerRepository = FakePlayerRepository(players),
            backupRepository = backups,
            settingsRepository = settings,
            exporter = BackupExporter(backups, settings, files) { NOW },
            files = files,
            errors = errors,
        ) { NOW }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `exporting writes the file and records the date`() = runTest {
        val vm = viewModel()
        vm.exportTo("folder")
        assertEquals(listOf("folder" to FakeBackupRepository.EXPORT), files.written)
        assertEquals(BackupSettings(lastBackupAt = NOW), settings.backup.value)
        assertEquals(BackupMessage.Saved, vm.uiState.value.message)

        vm.messageShown()
        files.refused += "refused"
        vm.exportTo("refused")
        assertEquals(BackupMessage.SaveFailed, vm.uiState.value.message)
        assertFalse(vm.uiState.value.busy)
    }

    @Test
    fun `the screen knows when no automatic backup is possible`() = runTest {
        assertTrue(viewModel().uiState.value.canAutoSave)
        files = FakeBackupFileStore(canAutoSave = false)
        val vm = viewModel()
        vm.exportTo("download")
        assertFalse(vm.uiState.value.canAutoSave)
        assertEquals(NOW, vm.uiState.value.lastBackupAt)
    }

    @Test
    fun `sharing prepares a copy and counts as a backup`() = runTest {
        val vm = viewModel()
        vm.share()
        assertEquals("content://share/" + vm.suggestedFileName(), vm.uiState.value.shareUri)
        assertEquals(NOW, settings.backup.value.lastBackupAt)
        vm.onShared()
        assertNull(vm.uiState.value.shareUri)
    }

    @Test
    fun `choosing the automatic file writes a backup at once and shows its name`() = runTest {
        val vm = viewModel()
        assertNull(vm.uiState.value.autoBackup)
        vm.setAutoFile("auto")
        assertEquals("auto", files.written.single().first)
        assertEquals(AutoBackupUi("auto.json", NOW), vm.uiState.value.autoBackup)
    }

    @Test
    fun `importing into an empty app merges directly and closes the restore offer`() = runTest {
        val backups = FakeBackupRepository(data = false)
        val vm = viewModel(backups, players = emptyList())
        assertTrue(vm.uiState.value.restoreOffer)
        vm.importFrom("file")
        assertEquals(ImportMode.MERGE, backups.imports.single().second)
        assertEquals(BackupMessage.Imported(ImportResult(1, 0, 0)), vm.uiState.value.message)
        assertFalse(vm.uiState.value.restoreOffer)
    }

    @Test
    fun `importing over existing data asks to merge or replace`() = runTest {
        val backups = FakeBackupRepository()
        val vm = viewModel(backups)
        vm.importFrom("file")
        assertEquals(1, vm.uiState.value.importRequest?.gameCount)
        assertTrue(backups.imports.isEmpty())
        vm.answerImport(ImportMode.REPLACE)
        assertEquals(ImportMode.REPLACE, backups.imports.single().second)
        assertNull(vm.uiState.value.importRequest)

        vm.importFrom("file")
        vm.answerImport(null)
        vm.answerImport(ImportMode.MERGE)
        assertEquals(1, backups.imports.size)
    }

    @Test
    fun `unreadable or invalid files are reported`() = runTest {
        val vm = viewModel()
        vm.importFrom("bad")
        assertEquals(BackupMessage.ImportFailed(BackupError.NOT_A_BACKUP), vm.uiState.value.message)
        vm.importFrom("missing")
        assertEquals(BackupMessage.ImportFailed(null), vm.uiState.value.message)
    }

    @Test
    fun `the restore offer shows only without any data, until answered`() = runTest {
        assertFalse(viewModel().uiState.value.restoreOffer)
        val empty = viewModel(players = emptyList())
        assertTrue(empty.uiState.value.restoreOffer)
        empty.startWithoutRestore()
        assertFalse(empty.uiState.value.restoreOffer)
    }

    @Test
    fun `the reminder can be postponed for a week`() = runTest {
        val vm = viewModel()
        assertEquals(BackupReminder.Reminder(null), vm.uiState.value.reminder)
        vm.snoozeReminder()
        assertEquals(NOW + 7 * BackupReminder.DAY_MS, settings.backup.value.reminderSnoozedUntil)
        assertNull(vm.uiState.value.reminder)
    }

    private companion object {
        /** Quarante jours après la partie d'exemple. */
        const val NOW = 1_766_200_000_000 + 40 * BackupReminder.DAY_MS
    }
}
