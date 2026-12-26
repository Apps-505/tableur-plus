package com.leclaude.tableurplus.data.settings

/**
 * Réglages et dates de la sauvegarde (docs/REGLES.md, § 8).
 *
 * @property autoBackupUri fichier de la sauvegarde automatique ; null : pas encore choisi.
 * @property autoBackupAt dernière écriture réussie dans ce fichier.
 * @property lastBackupAt dernière sauvegarde, automatique, exportée ou partagée.
 * @property reminderSnoozedUntil rappel reporté jusqu'à cette date.
 * @property restoreOfferDone la proposition de restauration au premier lancement a reçu une réponse.
 */
data class BackupSettings(
    val autoBackupUri: String? = null,
    val autoBackupAt: Long? = null,
    val lastBackupAt: Long? = null,
    val reminderSnoozedUntil: Long? = null,
    val restoreOfferDone: Boolean = false,
)
