package com.leclaude.tableurplus.data.db.counter

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.Transaction
import androidx.room3.Update
import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.GamePlayerEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import com.leclaude.tableurplus.data.db.SetupChangeEntity
import kotlinx.coroutines.flow.Flow

/** Compteur et nombre de parties qui l'utilisent. */
data class CounterWithUse(@Embedded val counter: CounterEntity, @ColumnInfo(name = "games") val games: Int)

data class CounterRoundWithScores(
    @Embedded val round: RoundEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["round_id"]) val scores: List<CounterScoreEntity>,
)

data class CounterChangeWithEnd(
    @Embedded val change: SetupChangeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["change_id"]) val details: CounterSetupChangeEntity,
)

data class CounterGameWithCounter(
    @Embedded val game: CounterGameEntity,
    @Relation(parentColumns = ["counter_id"], entityColumns = ["id"]) val counter: CounterEntity,
)

/** Une partie d'un compteur complète, lue en une seule transaction. */
data class CounterGameWithDetails(
    @Embedded val game: GameEntity,
    @Relation(entity = CounterGameEntity::class, parentColumns = ["id"], entityColumns = ["game_id"])
    val details: CounterGameWithCounter,
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"]) val players: List<GamePlayerEntity>,
    @Relation(entity = RoundEntity::class, parentColumns = ["id"], entityColumns = ["game_id"])
    val rounds: List<CounterRoundWithScores>,
    @Relation(entity = SetupChangeEntity::class, parentColumns = ["id"], entityColumns = ["game_id"])
    val changes: List<CounterChangeWithEnd> = emptyList(),
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"])
    val draftScores: List<CounterDraftScoreEntity> = emptyList(),
)

/** Requêtes propres aux compteurs ; celles des tables communes sont dans `GameDao`. */
@Suppress("TooManyFunctions") // Un DAO regroupe naturellement beaucoup de requêtes.
@Dao
abstract class CounterDao {
    /** Du dernier utilisé au plus ancien ; un compteur sans partie compte depuis sa création. */
    @Query(
        "SELECT counters.*, COUNT(games.id) AS games FROM counters " +
            "LEFT JOIN counter_games ON counter_games.counter_id = counters.id " +
            "LEFT JOIN games ON games.id = counter_games.game_id " +
            "GROUP BY counters.id " +
            "ORDER BY MAX(counters.created_at, COALESCE(MAX(games.last_activity_at), 0)) DESC, counters.id DESC",
    )
    abstract fun observeCounters(): Flow<List<CounterWithUse>>

    @Query("SELECT * FROM counters WHERE id = :counterId")
    abstract suspend fun getCounter(counterId: Long): CounterEntity?

    @Query("SELECT * FROM counters ORDER BY id")
    abstract suspend fun getAllCounters(): List<CounterEntity>

    /** Leurs parties doivent être supprimées avant. */
    @Query("DELETE FROM counters")
    abstract suspend fun deleteAllCounters()

    @Query("SELECT * FROM counters WHERE name_key = :nameKey")
    abstract suspend fun findByKey(nameKey: String): CounterEntity?

    @Query("SELECT COUNT(*) FROM counter_games WHERE counter_id = :counterId")
    abstract suspend fun gameCount(counterId: Long): Int

    @Insert
    abstract suspend fun insertCounter(counter: CounterEntity): Long

    @Update
    abstract suspend fun updateCounter(counter: CounterEntity)

    /** Nombre de lignes supprimées : 0 si une partie utilise le compteur. */
    @Query(
        "DELETE FROM counters WHERE id = :counterId " +
            "AND NOT EXISTS (SELECT 1 FROM counter_games WHERE counter_id = :counterId)",
    )
    abstract suspend fun deleteUnused(counterId: Long): Int

    /** Parties de tous les compteurs, de la plus récente à la plus ancienne. */
    @Transaction
    @Query("SELECT * FROM games WHERE type = 'counter' ORDER BY created_at DESC, id DESC")
    abstract fun observeAll(): Flow<List<CounterGameWithDetails>>

    @Transaction
    @Query("SELECT * FROM games WHERE type = 'counter' AND id = :gameId")
    abstract fun observe(gameId: Long): Flow<CounterGameWithDetails?>

    @Transaction
    @Query("SELECT * FROM games WHERE type = 'counter' AND id = :gameId")
    abstract suspend fun get(gameId: Long): CounterGameWithDetails?

    /** Parties de tous les compteurs, pour la sauvegarde. */
    @Transaction
    @Query("SELECT * FROM games WHERE type = 'counter' ORDER BY id")
    abstract suspend fun getAll(): List<CounterGameWithDetails>

    /** Compteur d'une partie ; null pour une partie d'un autre jeu. */
    @Query("SELECT counter_id FROM counter_games WHERE game_id = :gameId")
    abstract suspend fun counterOf(gameId: Long): Long?

    @Insert
    abstract suspend fun insertGame(game: CounterGameEntity)

    @Insert
    abstract suspend fun insertScores(scores: List<CounterScoreEntity>)

    @Insert
    abstract suspend fun insertChange(change: CounterSetupChangeEntity)

    @Query("DELETE FROM counter_draft_scores WHERE game_id = :gameId")
    abstract suspend fun deleteDraftScores(gameId: Long)

    @Insert
    abstract suspend fun insertDraftScores(scores: List<CounterDraftScoreEntity>)

    /** Remplace la saisie de la manche en cours, en une transaction. */
    @Transaction
    open suspend fun replaceDraft(gameId: Long, scores: List<CounterDraftScoreEntity>) {
        deleteDraftScores(gameId)
        insertDraftScores(scores)
    }
}
