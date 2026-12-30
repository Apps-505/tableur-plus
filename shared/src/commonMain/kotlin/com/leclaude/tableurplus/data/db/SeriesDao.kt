package com.leclaude.tableurplus.data.db

import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.Transaction
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.series.Series
import kotlinx.coroutines.flow.Flow

/** Série et ses parties. */
data class SeriesWithGames(
    @Embedded val series: SeriesEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["series_id"]) val games: List<SeriesGameEntity>,
) {
    /** Null si le jeu est inconnu (ajouté par une version plus récente). */
    fun toDomain(): Series? = GameType.fromCode(series.type)?.let { type ->
        Series(
            id = series.id,
            game = PlayedGame(type, counter = series.counterId.takeIf { it != NO_COUNTER }),
            name = series.name,
            gameIds = games.map { it.gameId }.toSet(),
        )
    }
}

@Dao
interface SeriesDao {
    @Transaction
    @Query("SELECT * FROM series ORDER BY id")
    fun observeAll(): Flow<List<SeriesWithGames>>

    @Transaction
    @Query("SELECT * FROM series ORDER BY id")
    suspend fun getAll(): List<SeriesWithGames>

    @Query("SELECT * FROM series WHERE id = :seriesId")
    suspend fun get(seriesId: Long): SeriesEntity?

    @Query("SELECT * FROM series WHERE type = :type AND counter_id = :counterId AND name_key = :nameKey")
    suspend fun findByKey(type: String, counterId: Long, nameKey: String): SeriesEntity?

    @Insert
    suspend fun insert(series: SeriesEntity): Long

    @Query("UPDATE series SET name = :name, name_key = :nameKey WHERE id = :seriesId")
    suspend fun rename(seriesId: Long, name: String, nameKey: String)

    /** Supprime la série ; ses parties restent. */
    @Query("DELETE FROM series WHERE id = :seriesId")
    suspend fun delete(seriesId: Long)

    @Query("DELETE FROM series")
    suspend fun deleteAll()

    /** Sans effet si la partie est déjà dans la série. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addGames(games: List<SeriesGameEntity>)

    @Query("DELETE FROM series_games WHERE series_id = :seriesId AND game_id = :gameId")
    suspend fun removeGame(seriesId: Long, gameId: Long)

    /** Retire la partie de toutes ses séries. */
    @Query("DELETE FROM series_games WHERE game_id = :gameId")
    suspend fun removeFromAll(gameId: Long)

    /** Une série sans partie n'est visible nulle part : elle disparaît avec la dernière. */
    @Query("DELETE FROM series WHERE id NOT IN (SELECT series_id FROM series_games)")
    suspend fun deleteEmpty()
}
