package com.leclaude.tableurplus.data.db.papayoo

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

data class PapayooRoundWithScores(
    @Embedded val round: RoundEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["round_id"]) val details: PapayooRoundEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["round_id"]) val scores: List<PapayooScoreEntity>,
)

data class PapayooChangeWithPlayers(
    @Embedded val change: SetupChangeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["change_id"]) val details: PapayooSetupChangeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["change_id"]) val players: List<SetupChangePlayerEntity>,
)

/** Une partie de Papayoo complète, lue en une seule transaction. */
data class PapayooGameWithDetails(
    @Embedded val game: GameEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"]) val settings: PapayooGameEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"]) val players: List<GamePlayerEntity>,
    @Relation(entity = RoundEntity::class, parentColumns = ["id"], entityColumns = ["game_id"])
    val rounds: List<PapayooRoundWithScores>,
    @Relation(entity = SetupChangeEntity::class, parentColumns = ["id"], entityColumns = ["game_id"])
    val changes: List<PapayooChangeWithPlayers> = emptyList(),
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"])
    val draftBets: List<PapayooDraftBetEntity> = emptyList(),
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"])
    val draftScores: List<PapayooDraftScoreEntity> = emptyList(),
)

/** Requêtes propres au Papayoo ; celles des tables communes sont dans `GameDao`. */
@Suppress("TooManyFunctions") // Un DAO regroupe naturellement beaucoup de requêtes.
@Dao
abstract class PapayooDao {
    /** Toutes les parties de Papayoo, de la plus récente à la plus ancienne. */
    @Transaction
    @Query("SELECT * FROM games WHERE type = 'papayoo' ORDER BY created_at DESC, id DESC")
    abstract fun observeAll(): Flow<List<PapayooGameWithDetails>>

    @Transaction
    @Query("SELECT * FROM games WHERE type = 'papayoo' ORDER BY created_at, id")
    abstract suspend fun getAll(): List<PapayooGameWithDetails>

    @Transaction
    @Query("SELECT * FROM games WHERE type = 'papayoo' AND id = :gameId")
    abstract fun observe(gameId: Long): Flow<PapayooGameWithDetails?>

    @Transaction
    @Query("SELECT * FROM games WHERE type = 'papayoo' AND id = :gameId")
    abstract suspend fun get(gameId: Long): PapayooGameWithDetails?

    @Insert
    abstract suspend fun insertSettings(settings: PapayooGameEntity)

    @Insert
    abstract suspend fun insertRound(round: PapayooRoundEntity)

    @Insert
    abstract suspend fun insertScores(scores: List<PapayooScoreEntity>)

    @Insert
    abstract suspend fun insertChange(change: PapayooSetupChangeEntity)

    @Query("UPDATE papayoo_games SET target = :target WHERE game_id = :gameId")
    abstract suspend fun setTarget(gameId: Long, target: Int)

    @Query("UPDATE papayoo_games SET draft_papayoo_suit = :suit WHERE game_id = :gameId")
    abstract suspend fun setDraftSuit(gameId: Long, suit: String?)

    @Query("UPDATE papayoo_games SET draft_detailed = :detailed WHERE game_id = :gameId")
    abstract suspend fun setDraftDetailed(gameId: Long, detailed: Boolean)

    @Query("DELETE FROM papayoo_draft_bets WHERE game_id = :gameId")
    abstract suspend fun deleteDraftBets(gameId: Long)

    @Insert
    abstract suspend fun insertDraftBets(bets: List<PapayooDraftBetEntity>)

    @Query("DELETE FROM papayoo_draft_scores WHERE game_id = :gameId")
    abstract suspend fun deleteDraftScores(gameId: Long)

    @Insert
    abstract suspend fun insertDraftScores(scores: List<PapayooDraftScoreEntity>)

    /** Remplace la saisie du début de manche, en une transaction. */
    @Transaction
    open suspend fun replaceDraft(gameId: Long, suit: String?, bets: List<PapayooDraftBetEntity>) {
        setDraftSuit(gameId, suit)
        deleteDraftBets(gameId)
        insertDraftBets(bets)
    }

    /** Remplace la saisie de fin de manche, en une transaction. */
    @Transaction
    open suspend fun replaceEntry(gameId: Long, detailed: Boolean, scores: List<PapayooDraftScoreEntity>) {
        setDraftDetailed(gameId, detailed)
        deleteDraftScores(gameId)
        insertDraftScores(scores)
    }
}
