package com.leclaude.tableurplus.data.backup

import kotlinx.serialization.Serializable

/**
 * Partie de Papayoo dans le fichier. [seats] : joueurs dans le sens des aiguilles d'une montre. [sourceGameId] : partie
 * d'origine d'une copie. [draft] : début de la manche en cours. Les codes texte sont ceux de la base.
 */
@Serializable
data class PapayooBackupGame(
    val id: Long,
    val createdAt: Long,
    val lastActivityAt: Long,
    val finishedAt: Long? = null,
    val finishedManually: Boolean = false,
    val sourceGameId: Long? = null,
    val target: Int,
    val seats: List<Long>,
    val firstDealer: Long,
    val dealerRotation: String,
    val variants: PapayooBackupVariants,
    val rounds: List<PapayooBackupRound>,
    val draft: PapayooBackupDraft? = null,
    val changes: List<PapayooBackupChange> = emptyList(),
)

@Serializable
data class PapayooBackupVariants(
    val grandSlam: Boolean = false,
    val payooOneBonus: Boolean = false,
    val betPenalty: String? = null,
    val betPenaltyPoints: Int? = null,
    val passRotation: String? = null,
    val passNoPassRound: Boolean = false,
    val exactScore: Boolean = false,
    val revengePoints: Int? = null,
)

@Serializable
data class PapayooBackupRound(
    val target: Int,
    val inherited: Boolean = false,
    val papayooSuit: String? = null,
    val papayooHolder: Long? = null,
    val payooOneHolder: Long? = null,
    val papayooGiver: Long? = null,
    val scores: List<PapayooBackupScore>,
)

@Serializable
data class PapayooBackupScore(val player: Long, val trickPoints: Int, val bet: Int? = null)

@Serializable
data class PapayooBackupDraft(val papayooSuit: String? = null, val bets: List<PapayooBackupBet> = emptyList())

@Serializable
data class PapayooBackupBet(val player: Long, val bet: Int)

/** Changement de paramètres valable à partir de la manche [beforeRound]. [seats] : joueurs présents ensuite. */
@Serializable
data class PapayooBackupChange(
    val beforeRound: Int,
    val seats: List<Long>,
    val nextDealer: Long,
    val dealerRotation: String,
    val variants: PapayooBackupVariants,
    val arrivals: List<BackupArrival> = emptyList(),
    val previousTarget: Int? = null,
    val target: Int? = null,
)
