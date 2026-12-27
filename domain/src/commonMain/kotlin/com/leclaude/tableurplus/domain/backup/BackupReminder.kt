package com.leclaude.tableurplus.domain.backup

/**
 * Rappel de sauvegarde, affiché sur l'accueil quand :
 * - la sauvegarde automatique n'est pas active (aucun fichier choisi) ;
 * - il y a des parties, et du nouveau depuis la dernière sauvegarde ;
 * - [INTERVAL_DAYS] jours se sont écoulés depuis la dernière sauvegarde, ou depuis la première partie sans sauvegarde
 *   ([MANUAL_INTERVAL_DAYS] si l'appareil ne permet pas la sauvegarde automatique) ;
 * - il n'est pas reporté (« Plus tard » le reporte de [SNOOZE_DAYS] jours).
 */
object BackupReminder {
    const val INTERVAL_DAYS = 30
    const val MANUAL_INTERVAL_DAYS = 7
    const val SNOOZE_DAYS = 7
    const val DAY_MS = 86_400_000L

    /** [daysSinceBackup] : null si aucune sauvegarde n'a jamais été faite. */
    data class Reminder(val daysSinceBackup: Int?)

    /** Dates utiles d'une partie : création, et dernier changement, fin comprise. */
    data class GameDates(val createdAt: Long, val changedAt: Long)

    /** Rappel à afficher, ou null. [canAutoSave] : l'appareil permet la sauvegarde automatique. */
    fun check(now: Long, settings: BackupSettings, games: List<GameDates>, canAutoSave: Boolean = true): Reminder? {
        val interval = if (canAutoSave) INTERVAL_DAYS else MANUAL_INTERVAL_DAYS
        val last = settings.lastBackupAt
        val snoozed = settings.reminderSnoozedUntil != null && now < settings.reminderSnoozedUntil
        val nothingNew = games.all { last != null && it.changedAt <= last }
        val since = last ?: games.minOfOrNull { it.createdAt } ?: now
        val days = ((now - since) / DAY_MS).toInt()
        return when {
            settings.autoBackupUri != null || snoozed || nothingNew || days < interval -> null
            else -> Reminder(daysSinceBackup = last?.let { days })
        }
    }

    fun snoozeUntil(now: Long): Long = now + SNOOZE_DAYS * DAY_MS
}
