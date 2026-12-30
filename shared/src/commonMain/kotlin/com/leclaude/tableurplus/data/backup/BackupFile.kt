package com.leclaude.tableurplus.data.backup

import kotlinx.serialization.Serializable

/**
 * Fichier de sauvegarde (JSON) : joueurs communs, compteurs, puis les parties de chaque jeu. Les identifiants n'ont de
 * sens qu'à l'intérieur du fichier ; ceux des parties sont uniques, tous jeux confondus.
 *
 * Évolution : ajouter un champ facultatif sans effet sur un score garde la [version]. Tout autre changement
 * l'incrémente, y compris un jeu de plus : une version précédente de l'appli refuse alors le fichier au lieu d'en
 * perdre une partie ou d'afficher un score faux.
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = CURRENT_VERSION,
    val exportedAt: Long,
    val players: List<BackupPlayer>,
    val papayoo: List<PapayooBackupGame> = emptyList(),
    val skyjo: List<SkyjoBackupGame> = emptyList(),
    val counters: List<CounterBackup> = emptyList(),
    val counterGames: List<CounterBackupGame> = emptyList(),
    val series: List<BackupSeries> = emptyList(),
    val skullKing: List<SkullKingBackupGame> = emptyList(),
) {
    companion object {
        /** Propre à cette appli : le fichier d'une autre est refusé, même s'il lui ressemble. */
        const val FORMAT = "tableur-plus"

        /** Version 2 : variante « Vengeance » du Papayoo. Version 3 : compteurs. Version 4 : Skull King. */
        const val CURRENT_VERSION = 4
    }
}

/** Début du fichier, lu en premier : il décide si le reste peut l'être. Commun à toutes les versions du format. */
@Serializable
data class BackupHeader(val format: String, val version: Int)

/** [icon] : identifiant de l'icône du joueur ; une icône inconnue est remplacée à l'import. */
@Serializable
data class BackupPlayer(val id: Long, val name: String, val icon: String? = null)

/**
 * [type] : jeu (`GameType.code`) ; [games] : identifiants de ses parties ; [counter] : identifiant de son compteur,
 * seulement pour une série de compteur.
 */
@Serializable
data class BackupSeries(val type: String, val name: String, val games: List<Long>, val counter: Long? = null)

/** Score de départ d'un joueur qui arrive ou revient en cours de partie. */
@Serializable
data class BackupArrival(val player: Long, val score: Int)
