package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.settings.DefaultSettingsRepository
import com.leclaude.tableurplus.domain.backup.BackupSettings
import com.leclaude.tableurplus.domain.settings.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {

    private lateinit var database: TableurPlusDatabase
    private lateinit var settings: DefaultSettingsRepository

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        settings = DefaultSettingsRepository(database.settingsDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun themeFollowsThePhoneUntilChosen() = runTest {
        assertEquals(ThemeMode.SYSTEM, settings.observeThemeMode().first())
        settings.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, settings.observeThemeMode().first())
        settings.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, settings.observeThemeMode().first())
    }

    @Test
    fun eachSettingKeepsTheOthers() = runTest {
        assertEquals(BackupSettings(), settings.observeBackup().first())
        settings.setThemeMode(ThemeMode.DARK)
        settings.setAutoBackupFile("auto")
        settings.backupDone(at = 5, automatic = true)
        settings.backupDone(at = 8, automatic = false)
        settings.snoozeBackupReminder(until = 20)
        settings.setRestoreOfferDone()
        assertEquals(BackupSettings("auto", 5, 8, 20, true), settings.observeBackup().first())
        assertEquals(ThemeMode.DARK, settings.observeThemeMode().first())

        // Un autre fichier : rien n'y est encore écrit.
        settings.setAutoBackupFile("other")
        assertEquals(BackupSettings("other", null, 8, 20, true), settings.observeBackup().first())
    }
}
