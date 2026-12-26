package com.leclaude.tableurplus.data.repository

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

    /** Renomme un joueur, avec les mêmes règles qu'à l'ajout. Ses parties et ses statistiques le suivent. */
    suspend fun renamePlayer(playerId: PlayerId, name: String): Result<Unit>

    /** Change l'icône d'un joueur (une icône déjà prise par un autre joueur est permise). */
    suspend fun setIcon(playerId: PlayerId, icon: String)
}

/** Nom de joueur refusé. */
sealed class PlayerNameError(message: String) : IllegalArgumentException(message) {
    class Blank : PlayerNameError("Le nom est vide")

    class AlreadyUsed(val name: String) : PlayerNameError("Le nom « $name » est déjà pris")
}
