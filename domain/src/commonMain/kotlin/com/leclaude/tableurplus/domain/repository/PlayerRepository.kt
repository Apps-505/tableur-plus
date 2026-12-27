package com.leclaude.tableurplus.domain.repository

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import kotlinx.coroutines.flow.Flow

/** Joueurs connus de l'application, communs à tous les jeux. */
interface PlayerRepository {
    /** Joueurs par ordre alphabétique, sans tenir compte des majuscules ni des accents. */
    fun observePlayers(): Flow<List<Player>>

    /**
     * Ajoute un joueur. Le nom nettoyé doit être non vide et unique (`PlayerNames`), sinon le résultat est un échec
     * ([PlayerNameError]). Sans [icon], une icône est tirée au hasard parmi celles qu'aucun joueur n'a.
     */
    suspend fun addPlayer(name: String, icon: String? = null): Result<Player>

    /**
     * Change le nom et l'icône d'un joueur, avec les mêmes règles de nom qu'à l'ajout. Une icône déjà prise par un
     * autre joueur est permise. Ses parties et ses statistiques le suivent.
     */
    suspend fun updatePlayer(playerId: PlayerId, name: String, icon: String): Result<Unit>

    /** Nombre de parties de chaque joueur, tous jeux confondus ; un joueur absent n'en a aucune. */
    fun observeGameCounts(): Flow<Map<PlayerId, Int>>

    /** Supprime un joueur qui n'a aucune partie. Faux, sans rien changer, s'il en a une. */
    suspend fun deletePlayer(playerId: PlayerId): Boolean
}

/** Nom de joueur refusé. */
sealed class PlayerNameError(message: String) : IllegalArgumentException(message) {
    class Blank : PlayerNameError("Le nom est vide")

    class AlreadyUsed(val name: String) : PlayerNameError("Le nom « $name » est déjà pris")
}
