package com.leclaude.tableurplus.domain.repository

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEdit
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import kotlinx.coroutines.flow.Flow

/**
 * Parties de Skyjo et leurs manches. Toutes les règles (validation, fin de partie, limites) viennent du domaine ;
 * une opération refusée lève une [IllegalArgumentException].
 */
@Suppress("TooManyFunctions") // Une fonction par opération sur une partie.
interface SkyjoRepository {
    /** Toutes les parties, de la plus récente à la plus ancienne. */
    fun observeGames(): Flow<List<SkyjoSavedGame>>

    fun observeGame(gameId: Long): Flow<SkyjoSavedGame?>

    /** Crée une partie et renvoie son identifiant. */
    suspend fun createGame(setup: SkyjoGameSetup): Long

    /** Enregistre la saisie de la manche en cours, pas encore validée. */
    suspend fun saveDraft(gameId: Long, draft: SkyjoRoundDraft)

    /** Ajoute la manche suivante et efface sa saisie ; la partie se termine si une règle de fin est remplie. */
    suspend fun addRound(gameId: Long, input: SkyjoRoundInput)

    /** Corrige la dernière manche, seule modifiable, avec les règles qu'elle avait ; la fin est recalculée. */
    suspend fun replaceLastRound(gameId: Long, input: SkyjoRoundInput)

    /**
     * Supprime la dernière manche ; la fin de partie est recalculée. Un changement de paramètres prévu
     * après elle est supprimé aussi.
     */
    suspend fun deleteLastRound(gameId: Long)

    /** Note si [player] a utilisé son kit de secours pendant la manche en cours. */
    suspend fun setKitUsed(gameId: Long, player: PlayerId, used: Boolean)

    /** Modifie les paramètres d'une partie en cours à partir de la prochaine manche. */
    suspend fun editGame(gameId: Long, edit: SkyjoGameEdit)

    /** Termine la partie sans attendre ; le classement est celui du moment. */
    suspend fun finishGame(gameId: Long)

    /** Rouvre une partie terminée. Si une règle de fin est remplie, [newEnd] doit permettre de continuer. */
    suspend fun resumeGame(gameId: Long, newEnd: SkyjoGameEnd? = null)

    /** Note que la partie vient d'être ouverte pour être jouée : elle devient la partie en cours de l'accueil. */
    suspend fun touchGame(gameId: Long)

    /**
     * Crée une copie en cours de la partie, avec toutes ses manches (marquées héritées) et ses changements de
     * paramètres ([newEnd] : mêmes conditions que [resumeGame]). Renvoie l'identifiant de la copie.
     */
    suspend fun duplicateGame(gameId: Long, newEnd: SkyjoGameEnd? = null): Long
}
