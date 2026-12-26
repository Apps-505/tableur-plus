package com.leclaude.tableurplus.data.db.skyjo

import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.Transaction
import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.GamePlayerEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import com.leclaude.tableurplus.data.db.SetupChangeEntity
import com.leclaude.tableurplus.data.db.SetupChangePlayerEntity
import kotlinx.coroutines.flow.Flow
import kotlin.collections.List

data class SkyjoRoundWithScores(
    @Embedded val round: RoundEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["round_id"]) val details: SkyjoRoundEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["round_id"]) val scores: List<SkyjoScoreEntity>,
)

data class SkyjoChangeWithPlayers(
    @Embedded val change: SetupChangeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["change_id"]) val details: SkyjoSetupChangeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["change_id"]) val players: List<SetupChangePlayerEntity>,
)

/** Une partie de Skyjo complète, lue en une seule transaction. */
data class SkyjoGameWithDetails(
    @Embedded val game: GameEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"]) val details: SkyjoGameEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"]) val players: List<GamePlayerEntity>,
    @Relation(entity = RoundEntity::class, parentColumns = ["id"], entityColumns = ["game_id"])
    val rounds: List<SkyjoRoundWithScores>,
    @Relation(entity = SetupChangeEntity::class, parentColumns = ["id"], entityColumns = ["game_id"])
    val changes: List<SkyjoChangeWithPlayers> = emptyList(),
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"])
    val usedKits: List<SkyjoUsedKitEntity> = emptyList(),
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"])
    val draftScores: List<SkyjoDraftScoreEntity> = emptyList(),
)

/** Requêtes propres au Skyjo ; celles des tables communes sont dans `GameDao`. */
@Suppress("TooManyFunctions") // Un DAO regroupe naturellement beaucoup de requêtes.
@Dao
abstract class SkyjoDao {
    /** Toutes les parties de Skyjo, de la plus récente à la plus ancienne. */
    @Transaction
    @Query("SELECT * FROM games WHERE type = 'skyjo' ORDER BY created_at DESC, id DESC")
    abstract fun observeAll(): Flow<List<SkyjoGameWithDetails>>

    @Transaction
    @Query("SELECT * FROM games WHERE type = 'skyjo' ORDER BY created_at, id")
    abstract suspend fun getAll(): List<SkyjoGameWithDetails>

    @Transaction
    @Query("SELECT * FROM games WHERE type = 'skyjo' AND id = :gameId")
    abstract fun observe(gameId: Long): Flow<SkyjoGameWithDetails?>

    @Transaction
    @Query("SELECT * FROM games WHERE type = 'skyjo' AND id = :gameId")
    abstract suspend fun get(gameId: Long): SkyjoGameWithDetails?

    @Insert
    abstract suspend fun insertGame(game: SkyjoGameEntity)

    @Insert
    abstract suspend fun insertRound(round: SkyjoRoundEntity)

    @Insert
    abstract suspend fun insertScores(scores: List<SkyjoScoreEntity>)

    @Insert
    abstract suspend fun insertChange(change: SkyjoSetupChangeEntity)

    @Query("INSERT OR IGNORE INTO skyjo_used_kits (game_id, player_id) VALUES (:gameId, :playerId)")
    abstract suspend fun insertUsedKit(gameId: Long, playerId: Long)

    @Query("DELETE FROM skyjo_used_kits WHERE game_id = :gameId AND player_id = :playerId")
    abstract suspend fun deleteUsedKit(gameId: Long, playerId: Long)

    @Query("DELETE FROM skyjo_used_kits WHERE game_id = :gameId")
    abstract suspend fun clearUsedKits(gameId: Long)

    @Query("UPDATE skyjo_games SET draft_closer_id = :playerId WHERE game_id = :gameId")
    abstract suspend fun setDraftCloser(gameId: Long, playerId: Long?)

    @Query("DELETE FROM skyjo_draft_scores WHERE game_id = :gameId")
    abstract suspend fun deleteDraftScores(gameId: Long)

    @Insert
    abstract suspend fun insertDraftScores(scores: List<SkyjoDraftScoreEntity>)

    /** Remplace la saisie de la manche en cours, en une transaction. */
    @Transaction
    open suspend fun replaceDraft(gameId: Long, closerId: Long?, scores: List<SkyjoDraftScoreEntity>) {
        setDraftCloser(gameId, closerId)
        deleteDraftScores(gameId)
        insertDraftScores(scores)
    }
}
