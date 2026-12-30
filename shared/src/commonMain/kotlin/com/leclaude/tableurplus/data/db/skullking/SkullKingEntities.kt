package com.leclaude.tableurplus.data.db.skullking

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.PlayerEntity
import com.leclaude.tableurplus.data.db.RoundEntity

// Tables propres au Skull King ; elles complètent les tables communes (docs/adr/0002-base-commune.md).

/** Variantes d'une partie. */
data class SkullKingVariantsColumns(
    @ColumnInfo(name = "kept_bonus") val keptBonus: Boolean,
    val kraken: Boolean,
    @ColumnInfo(name = "white_whale") val whiteWhale: Boolean,
    val loot: Boolean,
)

/** Plis perdus d'une manche. */
data class SkullKingLostTricksColumns(
    @ColumnInfo(name = "kraken_trick") val krakenTrick: Boolean = false,
    @ColumnInfo(name = "whale_trick") val whaleTrick: Boolean = false,
)

/** Réglages d'une partie de Skull King et saisie de sa manche en cours. */
@Entity(
    tableName = "skull_king_games",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["first_dealer_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("first_dealer_id")],
)
data class SkullKingGameEntity(
    @PrimaryKey @ColumnInfo(name = "game_id") val gameId: Long,
    @ColumnInfo(name = "first_dealer_id") val firstDealerId: Long,
    /** Manches prévues, départages compris. */
    @ColumnInfo(name = "round_count") val roundCount: Int,
    @Embedded(prefix = "variant_") val variants: SkullKingVariantsColumns,
    /** Manche en cours lancée : ses mises sont faites. */
    @ColumnInfo(name = "draft_bids_confirmed") val draftBidsConfirmed: Boolean = false,
    @Embedded(prefix = "draft_") val draftLostTricks: SkullKingLostTricksColumns = SkullKingLostTricksColumns(),
)

/** Ce qu'une manche de Skull King ajoute à la manche commune. */
@Entity(
    tableName = "skull_king_rounds",
    foreignKeys = [
        ForeignKey(
            entity = RoundEntity::class,
            parentColumns = ["id"],
            childColumns = ["round_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class SkullKingRoundEntity(
    @PrimaryKey @ColumnInfo(name = "round_id") val roundId: Long,
    /** Cartes distribuées à chaque joueur. */
    val cards: Int,
    @Embedded val lostTricks: SkullKingLostTricksColumns,
)

/** Mise, plis et bonus d'un joueur à une manche. */
@Entity(
    tableName = "skull_king_scores",
    primaryKeys = ["round_id", "player_id"],
    foreignKeys = [
        ForeignKey(
            entity = RoundEntity::class,
            parentColumns = ["id"],
            childColumns = ["round_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("player_id")],
)
data class SkullKingScoreEntity(
    @ColumnInfo(name = "round_id") val roundId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
    val bid: Int,
    val tricks: Int,
    val bonus: Int,
)

/** Saisie d'un joueur dans la manche en cours, pas encore validée ; null : pas encore saisi. */
@Entity(
    tableName = "skull_king_draft_scores",
    primaryKeys = ["game_id", "player_id"],
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("player_id")],
)
data class SkullKingDraftScoreEntity(
    @ColumnInfo(name = "game_id") val gameId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
    val bid: Int?,
    val tricks: Int?,
    val bonus: Int?,
)
