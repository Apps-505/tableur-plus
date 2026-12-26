package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.data.backup.BackupReminder.GameDates
import com.leclaude.tableurplus.data.backup.BackupReminder.Reminder
import com.leclaude.tableurplus.data.settings.BackupSettings
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BackupReminderTest {

    private val day = BackupReminder.DAY_MS
    private val games = listOf(GameDates(createdAt = 0, changedAt = 10 * day))

    private fun check(today: Int, settings: BackupSettings = BackupSettings(), dates: List<GameDates> = games) =
        BackupReminder.check(today * day, settings, dates)

    @Test
    fun `without any backup, it waits 30 days after the first game`() {
        assertNull(check(29))
        assertEquals(Reminder(null), check(30))
        assertNull(check(400, dates = emptyList()))
    }

    @Test
    fun `after a backup, it waits 30 days and needs something new`() {
        assertNull(check(90, BackupSettings(lastBackupAt = 20 * day)))
        assertNull(check(34, BackupSettings(lastBackupAt = 5 * day)))
        assertEquals(Reminder(35), check(40, BackupSettings(lastBackupAt = 5 * day)))
    }

    @Test
    fun `it can be postponed, and never shows with the automatic backup`() {
        assertNull(check(40, BackupSettings(reminderSnoozedUntil = 41 * day)))
        assertEquals(Reminder(null), check(41, BackupSettings(reminderSnoozedUntil = 41 * day)))
        assertNull(check(400, BackupSettings(autoBackupUri = "auto")))
    }
}
