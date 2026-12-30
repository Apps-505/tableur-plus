package com.leclaude.tableurplus.data.backup

import kotlinx.serialization.Serializable

/**
 * Compteur créé par l'utilisateur. [order] : `highest` ou `lowest`, le total qui gagne. [end] : fin proposée à chaque
 * nouvelle partie. [icon] : une icône inconnue est remplacée à l'import.
 */
@Serializable
data class CounterBackup(
    val id: Long,
    val createdAt: Long,
    val name: String,
    val icon: String? = null,
    val order: String,
    val end: CounterBackupEnd,
)

/** Fin de partie : un score, un nombre de manches, ou à la main si les deux sont absents. */
@Serializable
data class CounterBackupEnd(val target: Int? = null, val rounds: Int? = null)

/**
 * Partie d'un compteur. [counter] : son identifiant dans le fichier. [seats] : joueurs dans l'ordre autour de la
 * table. [sourceGameId] : partie d'origine d'une copie.
 */
@Serializable
data class CounterBackupGame(
    val id: Long,
    val counter: Long,
    val createdAt: Long,
    val lastActivityAt: Long,
    val finishedAt: Long? = null,
    val finishedManually: Boolean = false,
    val sourceGameId: Long? = null,
    val seats: List<Long>,
    val end: CounterBackupEnd,
    val rounds: List<CounterBackupRound>,
    val changes: List<CounterBackupChange> = emptyList(),
)

@Serializable
data class CounterBackupRound(val inherited: Boolean = false, val scores: List<CounterBackupScore>)

@Serializable
data class CounterBackupScore(val player: Long, val points: Int)

/** Fin valable à partir de la manche [beforeRound]. */
@Serializable
data class CounterBackupChange(val beforeRound: Int, val end: CounterBackupEnd)
