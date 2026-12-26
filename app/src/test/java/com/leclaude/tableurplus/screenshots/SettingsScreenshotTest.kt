package com.leclaude.tableurplus.screenshots

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.backup.BackupMapper
import com.leclaude.tableurplus.data.settings.ThemeMode
import com.leclaude.tableurplus.feature.backup.AutoBackupUi
import com.leclaude.tableurplus.feature.backup.BackupActions
import com.leclaude.tableurplus.feature.backup.BackupUiState
import com.leclaude.tableurplus.feature.backup.EndOfGamePrompt
import com.leclaude.tableurplus.feature.backup.EndOfGamePromptDialog
import com.leclaude.tableurplus.feature.backup.ImportDialog
import com.leclaude.tableurplus.feature.settings.AboutDialog
import com.leclaude.tableurplus.feature.settings.SettingsForm
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

/** Volet « Réglages », sauvegarde et fenêtres associées. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class SettingsScreenshotTest : ScreenshotTest() {

    private fun at(date: String) = LocalDateTime.parse(date).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val now = at("2026-12-26T18:00")
    private val saved = BackupUiState(
        now = now,
        autoBackup = AutoBackupUi("tableur-plus.json", at("2026-12-25T22:40")),
    )

    @Composable
    private fun Settings(backup: BackupUiState, theme: ThemeMode = ThemeMode.SYSTEM) =
        SettingsForm(theme, onTheme = {}, backup, BackupActions(), version = "0.4.0", onAbout = {})

    @Test
    fun automaticBackup() = capture("settings") { Settings(saved) }

    @Test
    fun automaticBackupDark() = capture("settings_dark", darkTheme = true) { Settings(saved, ThemeMode.DARK) }

    @Test
    fun noFile() = capture("settings_no_file") { Settings(BackupUiState(now = now)) }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h640dp-xhdpi")
    fun smallPhoneEnglish() = capture("settings_small_en") {
        Settings(saved.copy(autoBackup = AutoBackupUi(null, at("2026-12-22T21:15"))))
    }

    @Test
    fun about() = capture("settings_about", screen = true) { AboutDialog("0.4.0", onDismiss = {}) }

    @Test
    fun importChoice() = capture("backup_import", screen = true) {
        val text = BackupMapper.encode(SampleGames.players, emptyList(), listOf(SkyjoGames.skyjobar()), exportedAt = 1)
        ImportDialog(BackupMapper.decode(text), onConfirm = {}, onDismiss = {})
    }

    @Test
    fun endOfGameFirstBackup() = capture("backup_choose_file", screen = true) {
        EndOfGamePromptDialog(EndOfGamePrompt.CHOOSE_FILE, onChooseFile = {}, onDismiss = {})
    }

    @Test
    fun endOfGameFailure() = capture("backup_failed", screen = true) {
        EndOfGamePromptDialog(EndOfGamePrompt.FAILED, onChooseFile = {}, onDismiss = {})
    }
}
