package com.leclaude.tableurplus.data.db

import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow
import kotlin.collections.List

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

    @Transaction
    @Query("SELECT * FROM games")
    abstract suspend fun getAll(): List<GameWithPlayers>

    /** Supprime toutes les parties ; leurs places, manches et changements suivent. */
    @Query("DELETE FROM games")
    abstract suspend fun deleteAll()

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

    @Query("SELECT * FROM games WHERE id = :gameId")
    abstract suspend fun get(gameId: Long): GameEntity?

    /** Copies directes d'une partie, de la plus ancienne à la plus récente. */
    @Query("SELECT * FROM games WHERE source_game_id = :gameId ORDER BY created_at, id")
    abstract suspend fun copiesOf(gameId: Long): List<GameEntity>

    @Query("UPDATE games SET source_game_id = :sourceGameId WHERE id = :gameId")
    abstract suspend fun setSource(gameId: Long, sourceGameId: Long?)

    @Query("SELECT * FROM rounds WHERE game_id = :gameId ORDER BY number")
    abstract suspend fun roundsOf(gameId: Long): List<RoundEntity>

    @Query("UPDATE rounds SET inherited = :inherited WHERE id = :roundId")
    abstract suspend fun setRoundInherited(roundId: Long, inherited: Boolean)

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
