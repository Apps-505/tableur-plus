package com.leclaude.tableurplus.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow
import kotlin.collections.List

/** Nombre de parties d'un joueur, tous jeux confondus. */
data class PlayerGameCount(@ColumnInfo(name = "player_id") val playerId: Long, val games: Int)

@Dao
interface PlayerDao {
    @Query("SELECT * FROM players")
    fun observeAll(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players")
    suspend fun getAll(): List<PlayerEntity>

    /** Supprime tous les joueurs, une fois toutes les parties supprimées. */
    @Query("DELETE FROM players")
    suspend fun deleteAll()

    @Query("SELECT * FROM players WHERE name_key = :key")
    suspend fun findByKey(key: String): PlayerEntity?

    /** Refuse un nom déjà pris (index unique) en levant une exception. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(player: PlayerEntity): Long

    /** Refuse un nom déjà pris (index unique) en levant une exception. */
    @Query("UPDATE players SET name = :name, name_key = :key, icon = :icon WHERE id = :playerId")
    suspend fun update(playerId: Long, name: String, key: String, icon: String)

    /** Nombre de parties de chaque joueur qui en a, y compris celles qu'il a rejointes en cours de route. */
    @Query(
        """
        SELECT player_id, COUNT(*) AS games FROM (
            SELECT player_id, game_id FROM game_players
            UNION
            SELECT s.player_id, c.game_id FROM setup_change_players s INNER JOIN setup_changes c ON c.id = s.change_id
        ) GROUP BY player_id
        """,
    )
    fun observeGameCounts(): Flow<List<PlayerGameCount>>

    /** Supprime un joueur qui n'a aucune partie ; sinon ne fait rien. Résultat : nombre de joueurs supprimés. */
    @Query(
        """
        DELETE FROM players WHERE id = :playerId
        AND NOT EXISTS (SELECT 1 FROM game_players WHERE player_id = :playerId)
        AND NOT EXISTS (SELECT 1 FROM setup_change_players WHERE player_id = :playerId)
        """,
    )
    suspend fun deleteUnused(playerId: Long): Int
}
