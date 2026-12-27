package com.leclaude.tableurplus.domain.repository

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEditing
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import kotlinx.coroutines.flow.Flow

/**
 * Parties de Papayoo et leurs manches. Toutes les règles (validation, fin de partie, cibles) viennent du domaine ;
 * une opération refusée lève une [IllegalArgumentException].
 */
@Suppress("TooManyFunctions") // Une fonction par opération sur une partie.
interface PapayooRepository {
    /** Toutes les parties, de la plus récente à la plus ancienne. */
    fun observeGames(): Flow<List<PapayooSavedGame>>

    fun observeGame(gameId: Long): Flow<PapayooSavedGame?>

    /** Crée une partie et renvoie son identifiant. */
    suspend fun createGame(setup: PapayooGameSetup, target: Int): Long

    /** Enregistre la saisie du début de la manche en cours (couleur du Papayoo, paris). */
    suspend fun saveDraft(gameId: Long, draft: PapayooRoundDraft)

    /** Enregistre la saisie de fin de la manche en cours, pas encore validée. */
    suspend fun saveEntry(gameId: Long, entry: PapayooEntryDraft)

    /**
     * Ajoute la manche suivante et efface la saisie de la manche en cours (début et fin).
     * La partie se termine si la cible est atteinte.
     */
    suspend fun addRound(gameId: Long, input: PapayooRoundInput)

    /** Corrige la dernière manche, avec les règles qu'elle avait ; la fin de partie est recalculée. */
    suspend fun replaceLastRound(gameId: Long, input: PapayooRoundInput)

    /**
     * Supprime la dernière manche ; la fin de partie est recalculée. Un changement de paramètres prévu
     * après elle est supprimé aussi.
     */
    suspend fun deleteLastRound(gameId: Long)

    /**
     * Modifie les paramètres d'une partie en cours à partir de la prochaine manche (voir [PapayooGameEditing]) :
     * joueurs, variantes, donneur, sens, cible. Une manche commencée est gardée si seules les variantes ou la cible
     * changent, effacée sinon.
     */
    suspend fun editGame(gameId: Long, edit: PapayooGameEdit)

    /** Termine la partie sans attendre la cible ; le classement est celui du moment. */
    suspend fun finishGame(gameId: Long)

    /**
     * Rouvre une partie terminée. Si un score atteint la cible, [newTarget] doit la relever
     * au-dessus de tous les scores.
     */
    suspend fun resumeGame(gameId: Long, newTarget: Int? = null)

    /** Note que la partie vient d'être ouverte pour être jouée : elle devient la partie en cours de l'accueil. */
    suspend fun touchGame(gameId: Long)

    /**
     * Crée une copie en cours de la partie, avec toutes ses manches (marquées héritées), ses changements de paramètres
     * et la même cible, ou [newTarget] (mêmes conditions que [resumeGame]). Renvoie l'identifiant de la copie.
     */
    suspend fun duplicateGame(gameId: Long, newTarget: Int? = null): Long
}
