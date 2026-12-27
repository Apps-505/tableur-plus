package com.leclaude.tableurplus.screenshots

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.core.AppInfo
import com.leclaude.tableurplus.domain.backup.CheckedBackup
import com.leclaude.tableurplus.domain.settings.ThemeMode
import com.leclaude.tableurplus.feature.backup.AutoBackupUi
import com.leclaude.tableurplus.feature.backup.BackupActions
import com.leclaude.tableurplus.feature.backup.BackupUiState
import com.leclaude.tableurplus.feature.backup.EndOfGamePrompt
import com.leclaude.tableurplus.feature.backup.EndOfGamePromptDialog
import com.leclaude.tableurplus.feature.backup.ImportDialog
import com.leclaude.tableurplus.feature.platform.IosInstallDialog
import com.leclaude.tableurplus.feature.settings.AboutDialog
import com.leclaude.tableurplus.feature.settings.ReportProblemDialog
import com.leclaude.tableurplus.feature.settings.SettingsForm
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

    private val info = AppInfo("0.4.0", "Pixel 8")
    private val now = at("2026-12-26T18:00")
    private val saved = BackupUiState(
        now = now,
        autoBackup = AutoBackupUi("tableur-plus.json", at("2026-12-25T22:40")),
    )

    @Composable
    private fun Settings(backup: BackupUiState, theme: ThemeMode = ThemeMode.SYSTEM, onInstall: (() -> Unit)? = null) =
        SettingsForm(
            theme,
            onTheme = {},
            backup,
            BackupActions(),
            version = "0.4.0",
            onReport = {},
            onAbout = {},
            onInstall,
        )

    @Test
    fun automaticBackup() = capture("settings") { Settings(saved) }

    @Test
    fun automaticBackupDark() = capture("settings_dark", darkTheme = true) { Settings(saved, ThemeMode.DARK) }

    @Test
    fun noFile() = capture("settings_no_file") { Settings(BackupUiState(now = now)) }

    /** Safari et Firefox : installation proposée, pas de sauvegarde automatique. */
    @Test
    fun web() = capture("settings_web") {
        Settings(BackupUiState(now, canAutoSave = false, lastBackupAt = at("2026-12-12T20:00")), onInstall = {})
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h640dp-xhdpi")
    fun smallPhoneEnglish() = capture("settings_small_en") {
        Settings(saved.copy(autoBackup = AutoBackupUi(null, at("2026-12-22T21:15"))))
    }

    @Test
    fun about() = capture("settings_about", screen = true) { AboutDialog("0.4.0", onDismiss = {}) }

    @Test
    fun reportProblem() = capture("settings_report", screen = true) { ReportProblemDialog(info, onDismiss = {}) }

    @Test
    fun reportProblemDark() = capture("settings_report_dark", darkTheme = true, screen = true) {
        ReportProblemDialog(info, onDismiss = {})
    }

    @Test
    fun importChoice() = capture("backup_import", screen = true) {
        ImportDialog(CheckedBackup(text = "", gameCount = 1), onConfirm = {}, onDismiss = {})
    }

    @Test
    fun endOfGameFirstBackup() = capture("backup_choose_file", screen = true) {
        EndOfGamePromptDialog(EndOfGamePrompt.CHOOSE_FILE, onConfirm = {}, onDismiss = {})
    }

    @Test
    fun endOfGamePermission() = capture("backup_permission", screen = true) {
        EndOfGamePromptDialog(EndOfGamePrompt.PERMISSION, onConfirm = {}, onDismiss = {})
    }

    @Test
    fun installOnIphone() = capture("install_ios", screen = true) { IosInstallDialog(onDismiss = {}) }

    @Test
    fun endOfGameFailure() = capture("backup_failed", screen = true) {
        EndOfGamePromptDialog(EndOfGamePrompt.FAILED, onConfirm = {}, onDismiss = {})
    }
}
