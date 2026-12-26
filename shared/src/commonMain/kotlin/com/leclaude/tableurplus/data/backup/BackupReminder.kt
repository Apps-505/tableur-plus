package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.data.settings.BackupSettings
import kotlin.collections.List

/**
 * Rappel de sauvegarde, affiché sur l'accueil quand :
 * - la sauvegarde automatique n'est pas active (aucun fichier choisi) ;
 * - il y a des parties, et du nouveau depuis la dernière sauvegarde ;
 * - [INTERVAL_DAYS] jours se sont écoulés depuis la dernière sauvegarde, ou depuis la première partie sans sauvegarde ;
 * - il n'est pas reporté (« Plus tard » le reporte de [SNOOZE_DAYS] jours).
 */
object BackupReminder {
    const val INTERVAL_DAYS = 30
    const val SNOOZE_DAYS = 7
    const val DAY_MS = 86_400_000L

    /** [daysSinceBackup] : null si aucune sauvegarde n'a jamais été faite. */
    data class Reminder(val daysSinceBackup: Int?)

    /** Dates utiles d'une partie : création, et dernier changement, fin comprise. */
    data class GameDates(val createdAt: Long, val changedAt: Long)

    /** Rappel à afficher, ou null. */
    fun check(now: Long, settings: BackupSettings, games: List<GameDates>): Reminder? {
        val last = settings.lastBackupAt
        val snoozed = settings.reminderSnoozedUntil != null && now < settings.reminderSnoozedUntil
        val nothingNew = games.all { last != null && it.changedAt <= last }
        val since = last ?: games.minOfOrNull { it.createdAt } ?: now
        val days = ((now - since) / DAY_MS).toInt()
        return when {
            settings.autoBackupUri != null || snoozed || nothingNew || days < INTERVAL_DAYS -> null
            else -> Reminder(daysSinceBackup = last?.let { days })
        }
    }

    fun snoozeUntil(now: Long): Long = now + SNOOZE_DAYS * DAY_MS
}
