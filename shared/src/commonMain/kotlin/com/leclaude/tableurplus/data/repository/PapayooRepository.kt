package com.leclaude.tableurplus.data.repository

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.EntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.RoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.RoundInput
import com.leclaude.tableurplus.domain.papayoo.rules.GameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.GameEditing
import com.leclaude.tableurplus.domain.papayoo.rules.GameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.SavedGame
import kotlinx.coroutines.flow.Flow

/**
 * Parties de Papayoo et leurs manches. Toutes les règles (validation, fin de partie, cibles) viennent du domaine ;
 * une opération refusée lève une [IllegalArgumentException].
 */
@Suppress("TooManyFunctions") // Une fonction par opération sur une partie.
interface PapayooRepository {
    /** Toutes les parties, de la plus récente à la plus ancienne. */
    fun observeGames(): Flow<List<SavedGame>>

    fun observeGame(gameId: Long): Flow<SavedGame?>

    /** Crée une partie et renvoie son identifiant. */
    suspend fun createGame(setup: GameSetup, target: Int): Long

    /** Enregistre la saisie du début de la manche en cours (couleur du Papayoo, paris). */
    suspend fun saveDraft(gameId: Long, draft: RoundDraft)

    /** Enregistre la saisie de fin de la manche en cours, pas encore validée. */
    suspend fun saveEntry(gameId: Long, entry: EntryDraft)

    /**
     * Ajoute la manche suivante et efface la saisie de la manche en cours (début et fin).
     * La partie se termine si la cible est atteinte.
     */
    suspend fun addRound(gameId: Long, input: RoundInput)

    /** Corrige la dernière manche, avec les règles qu'elle avait ; la fin de partie est recalculée. */
    suspend fun replaceLastRound(gameId: Long, input: RoundInput)

    /**
     * Supprime la dernière manche ; la fin de partie est recalculée. Un changement de paramètres prévu
     * après elle est supprimé aussi.
     */
    suspend fun deleteLastRound(gameId: Long)

    /**
     * Modifie les paramètres d'une partie en cours à partir de la prochaine manche (voir [GameEditing]) :
     * joueurs, variantes, donneur, sens, cible. Une manche commencée est gardée si seules les variantes ou la cible
     * changent, effacée sinon.
     */
    suspend fun editGame(gameId: Long, edit: GameEdit)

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
