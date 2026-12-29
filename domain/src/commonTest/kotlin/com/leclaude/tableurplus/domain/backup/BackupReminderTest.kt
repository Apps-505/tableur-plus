package com.leclaude.tableurplus.domain.backup

import com.leclaude.tableurplus.domain.backup.BackupReminder.GameDates
import com.leclaude.tableurplus.domain.backup.BackupReminder.Reminder
import kotlin.test.Test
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
        val later = listOf(GameDates(createdAt = 5 * day, changedAt = 10 * day))
        assertNull(check(34, dates = later))
        assertEquals(Reminder(null), check(35, dates = later))
    }

    @Test
    fun `the delay runs from the oldest game, wherever it is in the list`() {
        val recent = GameDates(createdAt = 20 * day, changedAt = 20 * day)
        listOf(games + recent, listOf(recent) + games).forEach { dates ->
            assertNull(check(29, dates = dates))
            assertEquals(Reminder(null), check(30, dates = dates))
        }
    }

    @Test
    fun `after a backup, it waits 30 days and needs something new`() {
        assertNull(check(90, BackupSettings(lastBackupAt = 20 * day)))
        assertNull(check(34, BackupSettings(lastBackupAt = 5 * day)))
        assertEquals(Reminder(35), check(40, BackupSettings(lastBackupAt = 5 * day)))
    }

    @Test
    fun `a game changed at the very moment of the backup is already in it`() {
        assertNull(check(60, BackupSettings(lastBackupAt = 10 * day)))
        assertEquals(Reminder(50), check(60, BackupSettings(lastBackupAt = 10 * day - 1)))
    }

    @Test
    fun `where no automatic backup is possible, it waits 7 days`() {
        fun manual(today: Int) =
            BackupReminder.check(today * day, BackupSettings(lastBackupAt = 5 * day), games, canAutoSave = false)
        assertNull(manual(11))
        assertEquals(Reminder(7), manual(12))
    }

    @Test
    fun `it can be postponed, and never shows with the automatic backup`() {
        assertNull(check(40, BackupSettings(reminderSnoozedUntil = 41 * day)))
        assertEquals(Reminder(null), check(41, BackupSettings(reminderSnoozedUntil = 41 * day)))
        assertNull(check(400, BackupSettings(autoBackupUri = "auto")))
    }

    @Test
    fun `postponed, it comes back 7 days later`() {
        assertEquals(17 * day, BackupReminder.snoozeUntil(10 * day))
    }
}
