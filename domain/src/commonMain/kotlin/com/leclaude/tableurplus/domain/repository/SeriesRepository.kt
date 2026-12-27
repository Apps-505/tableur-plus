package com.leclaude.tableurplus.domain.repository

import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.series.SeriesChoice
import kotlinx.coroutines.flow.Flow

/** Séries de parties, communes à tous les jeux. Une série qui n'a plus de partie disparaît. */
interface SeriesRepository {
    fun observeSeries(): Flow<List<Series>>

    /**
     * Range une partie dans les séries de [choice], et seulement dans celles-là. Un nom à créer déjà pris par une
     * série du même jeu désigne cette série. Une série d'un autre jeu est refusée.
     */
    suspend fun setSeries(gameId: Long, choice: SeriesChoice)

    /** Ajoute des parties du même jeu à une série. */
    suspend fun addGames(seriesId: Long, gameIds: Set<Long>)

    suspend fun removeGame(seriesId: Long, gameId: Long)

    /** Le nom nettoyé doit être non vide et unique pour ce jeu, sinon le résultat est un échec ([SeriesNameError]). */
    suspend fun rename(seriesId: Long, name: String): Result<Unit>

    /** Supprime la série ; ses parties restent. */
    suspend fun delete(seriesId: Long)
}

/** Nom de série refusé. */
sealed class SeriesNameError(message: String) : IllegalArgumentException(message) {
    class Blank : SeriesNameError("Le nom est vide")

    class AlreadyUsed(val name: String) : SeriesNameError("Le nom « $name » est déjà pris")
}
