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
@Suppress("TooManyFunctions") // Un DAO regroupe naturellement beaucoup de requêtes.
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

    /** Note que la partie vient d'être utilisée : elle devient la partie en cours de l'accueil. */
    @Query("UPDATE games SET last_activity_at = :at WHERE id = :gameId")
    abstract suspend fun touch(gameId: Long, at: Long)

    /** [at] null : la partie est en cours. */
    @Query("UPDATE games SET finished_at = :at, finished_manually = :manually WHERE id = :gameId")
    abstract suspend fun setFinish(gameId: Long, at: Long?, manually: Boolean)

    /** Supprime une manche ; ses scores suivent. */
    @Query("DELETE FROM rounds WHERE game_id = :gameId AND number = :number")
    abstract suspend fun deleteRound(gameId: Long, number: Int)

    /** Supprime les changements prévus à partir de la manche [fromRound]. */
    @Query("DELETE FROM setup_changes WHERE game_id = :gameId AND before_round >= :fromRound")
    abstract suspend fun deleteChangesFrom(gameId: Long, fromRound: Int)

    /** Crée une partie et place ses joueurs, en une transaction. */
    @Transaction
    open suspend fun createGame(game: GameEntity, seating: List<Long>): Long {
        val gameId = insertGame(game)
        insertPlayers(seating.mapIndexed { seat, playerId -> GamePlayerEntity(gameId, seat, playerId) })
        return gameId
    }
}
