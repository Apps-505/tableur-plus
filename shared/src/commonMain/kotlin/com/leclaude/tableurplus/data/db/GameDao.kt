package com.leclaude.tableurplus.data.db

import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

/** Partie d'un jeu quelconque et ses places, sans ce qui est propre au jeu. */
data class GameWithPlayers(
    @Embedded val game: GameEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"]) val players: List<GamePlayerEntity>,
)

/** Requêtes communes à tous les jeux ; celles d'un jeu vont dans son propre DAO. */
@Dao
abstract class GameDao {
    /** Toutes les parties, tous jeux confondus, de la plus récente à la plus ancienne. */
    @Transaction
    @Query("SELECT * FROM games ORDER BY created_at DESC, id DESC")
    abstract fun observeAll(): Flow<List<GameWithPlayers>>

    @Insert
    abstract suspend fun insertGame(game: GameEntity): Long

    @Insert
    abstract suspend fun insertPlayers(players: List<GamePlayerEntity>)

    @Insert
    abstract suspend fun insertRound(round: RoundEntity): Long

    @Insert
    abstract suspend fun insertChange(change: SetupChangeEntity): Long

    @Insert
    abstract suspend fun insertChangePlayers(players: List<SetupChangePlayerEntity>)

    @Query("DELETE FROM games WHERE id = :gameId")
    abstract suspend fun deleteGame(gameId: Long)

    /** Crée une partie et place ses joueurs, en une transaction. */
    @Transaction
    open suspend fun createGame(game: GameEntity, seating: List<Long>): Long {
        val gameId = insertGame(game)
        insertPlayers(seating.mapIndexed { seat, playerId -> GamePlayerEntity(gameId, seat, playerId) })
        return gameId
    }
}
