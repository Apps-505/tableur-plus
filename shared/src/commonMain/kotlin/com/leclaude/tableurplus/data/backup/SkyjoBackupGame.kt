package com.leclaude.tableurplus.data.backup

import kotlinx.serialization.Serializable

/**
 * Partie de Skyjo dans le fichier. [seats] : joueurs dans l'ordre autour de la table. [sourceGameId] : partie d'origine
 * d'une copie. [usedKits] : joueurs qui ont utilisé leur kit de secours pendant la manche en cours.
 */
@Serializable
data class SkyjoBackupGame(
    val id: Long,
    val createdAt: Long,
    val lastActivityAt: Long,
    val finishedAt: Long? = null,
    val finishedManually: Boolean = false,
    val sourceGameId: Long? = null,
    val seats: List<Long>,
    val settings: SkyjoBackupSettings,
    val rounds: List<SkyjoBackupRound>,
    val usedKits: List<Long> = emptyList(),
    val changes: List<SkyjoBackupChange> = emptyList(),
)

/** [pointLimit] : null dans une partie en nombre de manches ; [maxRounds] est alors obligatoire. */
@Serializable
data class SkyjoBackupSettings(
    val pointLimit: Int? = null,
    val maxRounds: Int? = null,
    val closingBonus: Boolean = false,
    val rescue: Boolean = false,
    val milestoneBonus: Int? = null,
    val survival: Boolean = false,
    val rescueKit: Boolean = false,
    val identicalRow: Boolean = false,
    val straight: Boolean = false,
    val gambler: Boolean = false,
    val gamblerOnLastTurn: Boolean = false,
    val doubleDiscard: Boolean = false,
    val meFirst: Boolean = false,
)

@Serializable
data class SkyjoBackupRound(val closer: Long, val inherited: Boolean = false, val scores: List<SkyjoBackupScore>)

/** [cards] : score saisi, avant bonus ou doublement. */
@Serializable
data class SkyjoBackupScore(val player: Long, val cards: Int)

/** Changement de paramètres valable à partir de la manche [beforeRound]. [seats] : joueurs présents ensuite. */
@Serializable
data class SkyjoBackupChange(
    val beforeRound: Int,
    val seats: List<Long>,
    val settings: SkyjoBackupSettings,
    val arrivals: List<BackupArrival> = emptyList(),
)
