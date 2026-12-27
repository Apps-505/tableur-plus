package com.leclaude.tableurplus.data.db.skyjo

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

// Tables propres au Skyjo ; elles complètent les tables communes (docs/adr/0002-base-commune.md).

/** Réglages d'une partie, intégrés dans une partie et dans un changement (voir `SkyjoSettingsMapper`). */
data class SkyjoSettingsColumns(
    /** Limite de points ; null pour une partie en nombre de manches. */
    @ColumnInfo(name = "point_limit") val pointLimit: Int?,
    /** Nombre de manches, facultatif avec une limite de points. */
    @ColumnInfo(name = "max_rounds") val maxRounds: Int?,
    @ColumnInfo(name = "closing_bonus") val closingBonus: Boolean,
    val rescue: Boolean,
    /** Bonus de palier ; null si la variante est désactivée. */
    @ColumnInfo(name = "milestone_bonus") val milestoneBonus: Int?,
    val survival: Boolean,
    @ColumnInfo(name = "rescue_kit") val rescueKit: Boolean,
    @ColumnInfo(name = "identical_row") val identicalRow: Boolean,
    val straight: Boolean,
    val gambler: Boolean,
    @ColumnInfo(name = "gambler_on_last_turn") val gamblerOnLastTurn: Boolean,
    @ColumnInfo(name = "double_discard") val doubleDiscard: Boolean,
    /** Ajoutée au schéma 5 : désactivée dans les parties déjà enregistrées. */
    @ColumnInfo(name = "me_first", defaultValue = "0") val meFirst: Boolean,
)

/** Réglages d'une partie de Skyjo et joueur qui a fermé, dans la saisie de sa manche en cours. */
@Entity(
    tableName = "skyjo_games",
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
            childColumns = ["draft_closer_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("draft_closer_id")],
)
data class SkyjoGameEntity(
    @PrimaryKey @ColumnInfo(name = "game_id") val gameId: Long,
    @Embedded(prefix = "setting_") val settings: SkyjoSettingsColumns,
    @ColumnInfo(name = "draft_closer_id") val draftCloserId: Long? = null,
)

/** Joueur qui a fermé une manche de Skyjo. */
@Entity(
    tableName = "skyjo_rounds",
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
            childColumns = ["closer_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("closer_id")],
)
data class SkyjoRoundEntity(
    @PrimaryKey @ColumnInfo(name = "round_id") val roundId: Long,
    @ColumnInfo(name = "closer_id") val closerId: Long,
)

/** Score des cartes d'un joueur pour une manche, avant bonus ou doublement. */
@Entity(
    tableName = "skyjo_scores",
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
data class SkyjoScoreEntity(
    @ColumnInfo(name = "round_id") val roundId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
    val cards: Int,
)

/** Réglages valables après un changement en cours de partie. */
@Entity(
    tableName = "skyjo_setup_changes",
    foreignKeys = [
        ForeignKey(
            entity = SetupChangeEntity::class,
            parentColumns = ["id"],
            childColumns = ["change_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class SkyjoSetupChangeEntity(
    @PrimaryKey @ColumnInfo(name = "change_id") val changeId: Long,
    @Embedded(prefix = "setting_") val settings: SkyjoSettingsColumns,
)

/** Kit de secours utilisé pendant la manche en cours. */
@Entity(
    tableName = "skyjo_used_kits",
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
data class SkyjoUsedKitEntity(
    @ColumnInfo(name = "game_id") val gameId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
)

/** Score d'un joueur dans la saisie de la manche en cours, pas encore validée. */
@Entity(
    tableName = "skyjo_draft_scores",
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
data class SkyjoDraftScoreEntity(
    @ColumnInfo(name = "game_id") val gameId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
    val cards: Int,
)
