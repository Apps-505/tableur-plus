package com.leclaude.tableurplus.domain.backup

/** Fusionner : ajouter ce qui manque. Remplacer : effacer les données actuelles, puis importer. */
enum class ImportMode { MERGE, REPLACE }

/** Bilan d'un import : parties ajoutées, parties déjà présentes (ignorées), joueurs créés. */
data class ImportResult(val gamesAdded: Int, val gamesSkipped: Int, val playersAdded: Int)

/** Fichier de sauvegarde lu et vérifié en entier : son [text], prêt à importer, et son nombre de parties. */
data class CheckedBackup(val text: String, val gameCount: Int)

/** Export et import de toutes les données (joueurs et parties de tous les jeux). */
interface BackupRepository {
    /** Texte du fichier de sauvegarde. */
    suspend fun export(): String

    /** Vrai si l'application contient au moins un joueur ou une partie. */
    suspend fun hasData(): Boolean

    /** Vérifie tout le contenu d'un fichier ; lève une [BackupException] s'il ne peut pas être importé. */
    fun check(text: String): CheckedBackup

    /**
     * Importe un fichier déjà vérifié, en une transaction.
     *
     * Les joueurs sont rapprochés par leur nom, comme à l'ajout ; les autres sont créés. En fusion, une partie déjà
     * présente (même jeu, même date de création, mêmes joueurs aux mêmes places) est ignorée.
     */
    suspend fun import(backup: CheckedBackup, mode: ImportMode): ImportResult
}
