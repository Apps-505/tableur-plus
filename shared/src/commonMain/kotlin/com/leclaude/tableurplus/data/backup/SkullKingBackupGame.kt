package com.leclaude.tableurplus.data.backup

import kotlinx.serialization.Serializable

/**
 * Partie de Skull King dans le fichier. [seats] : joueurs dans le sens horaire. [firstDealer] : joueur qui distribue la
 * première manche. [roundCount] : manches prévues, départages compris. [sourceGameId] : partie d'origine d'une copie.
 */
@Serializable
data class SkullKingBackupGame(
    val id: Long,
    val createdAt: Long,
    val lastActivityAt: Long,
    val finishedAt: Long? = null,
    val finishedManually: Boolean = false,
    val sourceGameId: Long? = null,
    val seats: List<Long>,
    val firstDealer: Long,
    val roundCount: Int,
    val variants: SkullKingBackupVariants,
    val rounds: List<SkullKingBackupRound>,
)

@Serializable
data class SkullKingBackupVariants(
    val keptBonus: Boolean = false,
    val kraken: Boolean = false,
    val whiteWhale: Boolean = false,
    val loot: Boolean = false,
)

/** [cards] : cartes de chaque joueur. [krakenTrick] et [whaleTrick] : pli que personne n'a remporté. */
@Serializable
data class SkullKingBackupRound(
    val cards: Int,
    val inherited: Boolean = false,
    val krakenTrick: Boolean = false,
    val whaleTrick: Boolean = false,
    val scores: List<SkullKingBackupScore>,
)

@Serializable
data class SkullKingBackupScore(val player: Long, val bid: Int, val tricks: Int, val bonus: Int = 0)
