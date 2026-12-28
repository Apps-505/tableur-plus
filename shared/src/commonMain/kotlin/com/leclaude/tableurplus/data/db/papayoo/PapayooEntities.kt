package com.leclaude.tableurplus.data.db.papayoo

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.PlayerEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import com.leclaude.tableurplus.data.db.SetupChangeEntity

// Tables propres au Papayoo ; elles complètent les tables communes (docs/adr/0002-base-commune.md).

/** Réglages de variantes. Les valeurs énumérées sont stockées en texte (voir `PapayooVariantsMapper`). */
data class PapayooVariantsColumns(
    @ColumnInfo(name = "grand_slam") val grandSlam: Boolean,
    @ColumnInfo(name = "payoo_one_bonus") val payooOneBonus: Boolean,
    @ColumnInfo(name = "bet_penalty") val betPenalty: String?,
    @ColumnInfo(name = "bet_penalty_points") val betPenaltyPoints: Int?,
    @ColumnInfo(name = "pass_rotation") val passRotation: String?,
    @ColumnInfo(name = "pass_no_pass_round") val passNoPassRound: Boolean,
    @ColumnInfo(name = "exact_score") val exactScore: Boolean,
    /** Points de la variante « Vengeance » ; null si elle est désactivée. */
    @ColumnInfo(name = "revenge_points") val revengePoints: Int?,
)

/** Réglages d'une partie de Papayoo et saisie de sa manche en cours. */
@Entity(
    tableName = "papayoo_games",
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
data class PapayooGameEntity(
    @PrimaryKey @ColumnInfo(name = "game_id") val gameId: Long,
    val target: Int,
    @Embedded(prefix = "variant_") val variants: PapayooVariantsColumns,
    @ColumnInfo(name = "first_dealer_id") val firstDealerId: Long,
    /** Sens de rotation du donneur (`DealerRotation`). */
    @ColumnInfo(name = "dealer_rotation") val dealerRotation: String,
    /** Couleur du Papayoo saisie au début de la manche en cours. */
    @ColumnInfo(name = "draft_papayoo_suit") val draftPapayooSuit: String? = null,
    /** Fin de manche en cours saisie en mode détaillé. */
    @ColumnInfo(name = "draft_detailed") val draftDetailed: Boolean = false,
)

/** Ce qu'une manche de Papayoo ajoute à la manche commune. */
@Entity(
    tableName = "papayoo_rounds",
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
            childColumns = ["papayoo_holder_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["payoo_one_holder_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["papayoo_giver_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("papayoo_holder_id"), Index("payoo_one_holder_id"), Index("papayoo_giver_id")],
)
data class PapayooRoundEntity(
    @PrimaryKey @ColumnInfo(name = "round_id") val roundId: Long,
    /** Cible en vigueur quand la manche a été jouée. */
    val target: Int,
    @ColumnInfo(name = "papayoo_suit") val papayooSuit: String?,
    @ColumnInfo(name = "papayoo_holder_id") val papayooHolderId: Long?,
    @ColumnInfo(name = "payoo_one_holder_id") val payooOneHolderId: Long?,
    /** Joueur qui a joué le Papayoo ; null dans une manche jouée sans la variante « Vengeance ». */
    @ColumnInfo(name = "papayoo_giver_id") val papayooGiverId: Long?,
)

/** Points des plis d'un joueur pour une manche, et son annonce s'il a parié. */
@Entity(
    tableName = "papayoo_scores",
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
data class PapayooScoreEntity(
    @ColumnInfo(name = "round_id") val roundId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
    @ColumnInfo(name = "trick_points") val trickPoints: Int,
    val bet: Int?,
)

/** Réglages valables après un changement en cours de partie. */
@Entity(
    tableName = "papayoo_setup_changes",
    foreignKeys = [
        ForeignKey(
            entity = SetupChangeEntity::class,
            parentColumns = ["id"],
            childColumns = ["change_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["next_dealer_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("next_dealer_id")],
)
data class PapayooSetupChangeEntity(
    @PrimaryKey @ColumnInfo(name = "change_id") val changeId: Long,
    @Embedded(prefix = "variant_") val variants: PapayooVariantsColumns,
    /** Donneur de la première manche jouée après le changement. */
    @ColumnInfo(name = "next_dealer_id") val nextDealerId: Long,
    @ColumnInfo(name = "dealer_rotation") val dealerRotation: String,
    /** Cible avant et après le changement ; null si elle ne change pas. */
    @ColumnInfo(name = "previous_target") val previousTarget: Int?,
    val target: Int?,
)

/** Pari annoncé au début de la manche en cours, avant de la jouer. */
@Entity(
    tableName = "papayoo_draft_bets",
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
data class PapayooDraftBetEntity(
    @ColumnInfo(name = "game_id") val gameId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
    val bet: Int,
)

/** Saisie de fin de manche d'un joueur, pas encore validée (`EntryDraft`). */
@Entity(
    tableName = "papayoo_draft_scores",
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
data class PapayooDraftScoreEntity(
    @ColumnInfo(name = "game_id") val gameId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
    /** Points des plis (saisie rapide) ; null : pas encore saisis. */
    @ColumnInfo(name = "trick_points") val trickPoints: Int?,
    @ColumnInfo(name = "has_papayoo") val hasPapayoo: Boolean,
    @ColumnInfo(name = "has_payoo_one") val hasPayooOne: Boolean,
    /** Payoos cochés (saisie détaillée) : le bit n vaut 1 si le Payoo n est coché. */
    val payoos: Int,
    @ColumnInfo(name = "has_detail_papayoo") val hasDetailPapayoo: Boolean,
    /** Joueur affiché en saisie détaillée. */
    @ColumnInfo(name = "is_detail_player") val isDetailPlayer: Boolean,
    /** Joueur qui a joué le Papayoo, dans les deux modes de saisie. */
    @ColumnInfo(name = "has_played_papayoo", defaultValue = "0") val hasPlayedPapayoo: Boolean,
)
