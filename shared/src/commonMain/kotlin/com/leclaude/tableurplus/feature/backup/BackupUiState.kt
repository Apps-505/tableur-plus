package com.leclaude.tableurplus.feature.backup

import com.leclaude.tableurplus.domain.backup.BackupError
import com.leclaude.tableurplus.domain.backup.BackupReminder
import com.leclaude.tableurplus.domain.backup.CheckedBackup
import com.leclaude.tableurplus.domain.backup.ImportMode
import com.leclaude.tableurplus.domain.backup.ImportResult

/** Message affiché après une sauvegarde ou un import. */
sealed interface BackupMessage {
    data object Saved : BackupMessage

    data object SaveFailed : BackupMessage

    data class Imported(val result: ImportResult) : BackupMessage

    /** [error] : null si le fichier n'a pas pu être lu. */
    data class ImportFailed(val error: BackupError?) : BackupMessage
}

/** Fichier de la sauvegarde automatique. [name] : null s'il est inconnu ; [savedAt] : null si rien n'y est écrit. */
data class AutoBackupUi(val name: String?, val savedAt: Long?)

/**
 * État de la sauvegarde, sur l'accueil et dans les réglages.
 *
 * @property reminder rappel à afficher sur l'accueil.
 * @property busy une sauvegarde ou un import est en cours.
 * @property importRequest fichier vérifié, en attente du choix entre fusionner et remplacer.
 * @property shareUri copie prête à partager : l'écran ouvre la feuille de partage, puis appelle `onShared`.
 * @property restoreOffer proposer de restaurer une sauvegarde (application vide, proposition jamais répondue).
 * @property autoBackup sauvegarde automatique, null tant qu'aucun fichier n'est choisi.
 * @property canAutoSave la sauvegarde automatique est possible ; sinon, [lastBackupAt] date la dernière sauvegarde.
 */
data class BackupUiState(
    val now: Long = 0,
    val reminder: BackupReminder.Reminder? = null,
    val busy: Boolean = false,
    val importRequest: CheckedBackup? = null,
    val message: BackupMessage? = null,
    val shareUri: String? = null,
    val restoreOffer: Boolean = false,
    val autoBackup: AutoBackupUi? = null,
    val canAutoSave: Boolean = true,
    val lastBackupAt: Long? = null,
)

/** Actions de sauvegarde, depuis l'accueil ou les réglages. */
data class BackupActions(
    val onExport: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onImport: () -> Unit = {},
    val onChooseAutoFile: () -> Unit = {},
    val onSnooze: () -> Unit = {},
    val onStartWithout: () -> Unit = {},
    val onAnswerImport: (ImportMode?) -> Unit = {},
)
