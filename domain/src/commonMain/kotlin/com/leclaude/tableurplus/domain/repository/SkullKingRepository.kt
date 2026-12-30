package com.leclaude.tableurplus.domain.repository

import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import kotlinx.coroutines.flow.Flow

/**
 * Parties de Skull King et leurs manches. Toutes les règles (validation, cartes, fin de partie) viennent du domaine ;
 * une opération refusée lève une [IllegalArgumentException].
 */
@Suppress("TooManyFunctions") // Une fonction par opération sur une partie.
interface SkullKingRepository {
    /** Toutes les parties, de la plus récente à la plus ancienne. */
    fun observeGames(): Flow<List<SkullKingSavedGame>>

    fun observeGame(gameId: Long): Flow<SkullKingSavedGame?>

    /** Crée une partie et renvoie son identifiant. */
    suspend fun createGame(setup: SkullKingGameSetup): Long

    /** Enregistre la saisie de la manche en cours, pas encore validée. */
    suspend fun saveDraft(gameId: Long, draft: SkullKingRoundDraft)

    /** Ajoute la manche suivante et efface sa saisie ; la partie se termine après la dernière manche prévue. */
    suspend fun addRound(gameId: Long, input: SkullKingRoundInput)

    /** Corrige la dernière manche, seule modifiable. */
    suspend fun replaceLastRound(gameId: Long, input: SkullKingRoundInput)

    /** Supprime la dernière manche et la saisie de la suivante, qui n'a plus le même nombre de cartes. */
    suspend fun deleteLastRound(gameId: Long)

    /** Termine la partie sans attendre, après une manche au moins ; le classement est celui du moment. */
    suspend fun finishGame(gameId: Long)

    /** Rouvre une partie terminée ; une manche s'ajoute si toutes sont déjà jouées (départage). */
    suspend fun resumeGame(gameId: Long)

    /** Note que la partie vient d'être ouverte pour être jouée : elle devient la partie en cours de l'accueil. */
    suspend fun touchGame(gameId: Long)

    /** Crée une copie en cours de la partie, avec toutes ses manches (marquées héritées). Renvoie son identifiant. */
    suspend fun duplicateGame(gameId: Long): Long
}
