package com.leclaude.tableurplus.domain.repository

import kotlin.Long

/** Opérations communes aux parties de tous les jeux ; celles d'un jeu vont dans son propre dépôt. */
interface GameRepository {
    /**
     * Supprime la partie, ses manches et ses statistiques. Si elle a été copiée, les manches qu'elle avait jouées
     * elle-même comptent désormais dans sa plus ancienne copie, pour rester comptées une seule fois.
     */
    suspend fun deleteGame(gameId: Long)
}
