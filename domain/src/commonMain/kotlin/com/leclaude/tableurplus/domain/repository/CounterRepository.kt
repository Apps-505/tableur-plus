package com.leclaude.tableurplus.domain.repository

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import kotlinx.coroutines.flow.Flow

/** Compteur proposé à « Nouvelle partie » ; [games] : nombre de parties qui l'utilisent. */
data class CounterUse(val counter: Counter, val games: Int)

/**
 * Compteurs, leurs parties et leurs manches. Toutes les règles (validation, fin de partie, limites) viennent du
 * domaine ; une opération refusée lève une [IllegalArgumentException].
 */
@Suppress("TooManyFunctions") // Une fonction par opération sur un compteur ou une partie.
interface CounterRepository {
    /** Tous les compteurs, du dernier utilisé au plus ancien. */
    fun observeCounters(): Flow<List<CounterUse>>

    /**
     * Crée un compteur et renvoie son identifiant ; celui de [counter] ne sert pas. Un nom refusé donne un échec
     * ([CounterNameError]).
     */
    suspend fun createCounter(counter: Counter): Result<Long>

    /** Modifie un compteur, avec les mêmes règles de nom. Son sens ne change plus dès qu'une partie l'utilise. */
    suspend fun updateCounter(counter: Counter): Result<Unit>

    /** Supprime un compteur qui n'a aucune partie. Faux, sans rien changer, s'il en a une. */
    suspend fun deleteCounter(counterId: Long): Boolean

    /** Parties de tous les compteurs, de la plus récente à la plus ancienne. */
    fun observeGames(): Flow<List<CounterSavedGame>>

    fun observeGame(gameId: Long): Flow<CounterSavedGame?>

    /** Crée une partie et renvoie son identifiant. */
    suspend fun createGame(counterId: Long, players: List<PlayerId>, end: CounterEnd): Long

    /** Enregistre la saisie de la manche en cours, pas encore validée. */
    suspend fun saveDraft(gameId: Long, draft: CounterRoundDraft)

    /** Ajoute la manche suivante et efface sa saisie ; la partie se termine si sa fin est atteinte. */
    suspend fun addRound(gameId: Long, scores: Map<PlayerId, Int>)

    /** Corrige la dernière manche, seule modifiable ; la fin est recalculée. */
    suspend fun replaceLastRound(gameId: Long, scores: Map<PlayerId, Int>)

    /** Supprime la dernière manche ; la fin est recalculée. Un changement prévu après elle est supprimé aussi. */
    suspend fun deleteLastRound(gameId: Long)

    /** Change la fin d'une partie en cours ; il doit rester au moins une manche à jouer. */
    suspend fun changeEnd(gameId: Long, end: CounterEnd)

    /** Termine la partie sans attendre, après une manche au moins ; le classement est celui du moment. */
    suspend fun finishGame(gameId: Long)

    /** Rouvre une partie terminée. Si sa fin est atteinte, [newEnd] doit permettre de continuer. */
    suspend fun resumeGame(gameId: Long, newEnd: CounterEnd? = null)

    /** Note que la partie vient d'être ouverte pour être jouée : elle devient la partie en cours de l'accueil. */
    suspend fun touchGame(gameId: Long)

    /**
     * Crée une copie en cours de la partie, avec toutes ses manches (marquées héritées) et ses changements de fin
     * ([newEnd] : mêmes conditions que [resumeGame]). Renvoie l'identifiant de la copie.
     */
    suspend fun duplicateGame(gameId: Long, newEnd: CounterEnd? = null): Long
}

/** Nom de compteur refusé. */
sealed class CounterNameError(message: String) : IllegalArgumentException(message) {
    class Blank : CounterNameError("Le nom est vide")

    /** Pris par un autre compteur, ou par un jeu de l'appli. */
    class AlreadyUsed(val name: String) : CounterNameError("Le nom « $name » est déjà pris")
}
