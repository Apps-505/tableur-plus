package com.leclaude.tableurplus.data.db.skullking

import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.Transaction
import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.GamePlayerEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import kotlinx.coroutines.flow.Flow

data class SkullKingRoundWithScores(
    @Embedded val round: RoundEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["round_id"]) val details: SkullKingRoundEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["round_id"]) val scores: List<SkullKingScoreEntity>,
)

/** Une partie de Skull King complète, lue en une seule transaction. */
data class SkullKingGameWithDetails(
    @Embedded val game: GameEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"]) val details: SkullKingGameEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"]) val players: List<GamePlayerEntity>,
    @Relation(entity = RoundEntity::class, parentColumns = ["id"], entityColumns = ["game_id"])
    val rounds: List<SkullKingRoundWithScores>,
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"])
    val draftScores: List<SkullKingDraftScoreEntity> = emptyList(),
)

/** Requêtes propres au Skull King ; celles des tables communes sont dans `GameDao`. */
@Suppress("TooManyFunctions") // Un DAO regroupe naturellement beaucoup de requêtes.
@Dao
abstract class SkullKingDao {
    /** Toutes les parties, de la plus récente à la plus ancienne. */
    @Transaction
    @Query("SELECT * FROM games WHERE type = 'skull_king' ORDER BY created_at DESC, id DESC")
    abstract fun observeAll(): Flow<List<SkullKingGameWithDetails>>

    @Transaction
    @Query("SELECT * FROM games WHERE type = 'skull_king' ORDER BY created_at, id")
    abstract suspend fun getAll(): List<SkullKingGameWithDetails>

    @Transaction
    @Query("SELECT * FROM games WHERE type = 'skull_king' AND id = :gameId")
    abstract fun observe(gameId: Long): Flow<SkullKingGameWithDetails?>

    @Transaction
    @Query("SELECT * FROM games WHERE type = 'skull_king' AND id = :gameId")
    abstract suspend fun get(gameId: Long): SkullKingGameWithDetails?

    @Insert
    abstract suspend fun insertSettings(settings: SkullKingGameEntity)

    @Insert
    abstract suspend fun insertRound(round: SkullKingRoundEntity)

    @Insert
    abstract suspend fun insertScores(scores: List<SkullKingScoreEntity>)

    @Query("UPDATE skull_king_games SET round_count = :roundCount WHERE game_id = :gameId")
    abstract suspend fun setRoundCount(gameId: Long, roundCount: Int)

    @Query(
        "UPDATE skull_king_games SET draft_bids_confirmed = :bidsConfirmed, draft_kraken_trick = :krakenTrick, " +
            "draft_whale_trick = :whaleTrick WHERE game_id = :gameId",
    )
    abstract suspend fun setDraft(gameId: Long, bidsConfirmed: Boolean, krakenTrick: Boolean, whaleTrick: Boolean)

    @Query("DELETE FROM skull_king_draft_scores WHERE game_id = :gameId")
    abstract suspend fun deleteDraftScores(gameId: Long)

    @Insert
    abstract suspend fun insertDraftScores(scores: List<SkullKingDraftScoreEntity>)
}
