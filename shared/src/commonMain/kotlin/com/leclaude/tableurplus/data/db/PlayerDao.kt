package com.leclaude.tableurplus.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {
    @Query("SELECT * FROM players")
    fun observeAll(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players")
    suspend fun getAll(): List<PlayerEntity>

    @Query("SELECT * FROM players WHERE name_key = :key")
    suspend fun findByKey(key: String): PlayerEntity?

    /** Refuse un nom déjà pris (index unique) en levant une exception. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(player: PlayerEntity): Long

    /** Refuse un nom déjà pris (index unique) en levant une exception. */
    @Query("UPDATE players SET name = :name, name_key = :key WHERE id = :playerId")
    suspend fun rename(playerId: Long, name: String, key: String)

    @Query("UPDATE players SET icon = :icon WHERE id = :playerId")
    suspend fun updateIcon(playerId: Long, icon: String)
}
