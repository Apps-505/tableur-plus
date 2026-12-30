package com.leclaude.tableurplus.data.db.counter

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
import com.leclaude.tableurplus.domain.model.ScoreOrder

// Tables propres aux compteurs ; elles complètent les tables communes (docs/adr/0017-base-des-compteurs.md).

/** Fin d'une partie, intégrée dans un compteur, une partie et un changement ; les deux null : à la main. */
data class CounterEndColumns(
    @ColumnInfo(name = "target") val target: Int?,
    @ColumnInfo(name = "rounds") val rounds: Int?,
)

/** Compteur créé par l'utilisateur ; ses parties sont dans `counter_games`. */
@Entity(tableName = "counters", indices = [Index(value = ["name_key"], unique = true)])
data class CounterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Clé d'unicité du nom (`PlayerNames.key`). */
    @ColumnInfo(name = "name_key") val nameKey: String,
    /** Identifiant de l'icône (catalogue `PlayerIcons`). */
    val icon: String,
    @ColumnInfo(name = "score_order") val scoreOrder: ScoreOrder,
    /** Fin proposée à chaque nouvelle partie. */
    @Embedded(prefix = "end_") val end: CounterEndColumns,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** Compteur d'une partie, et fin choisie à sa création. */
@Entity(
    tableName = "counter_games",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CounterEntity::class,
            parentColumns = ["id"],
            childColumns = ["counter_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("counter_id")],
)
data class CounterGameEntity(
    @PrimaryKey @ColumnInfo(name = "game_id") val gameId: Long,
    @ColumnInfo(name = "counter_id") val counterId: Long,
    @Embedded(prefix = "end_") val end: CounterEndColumns,
)

/** Points d'un joueur à une manche. */
@Entity(
    tableName = "counter_scores",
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
data class CounterScoreEntity(
    @ColumnInfo(name = "round_id") val roundId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
    val points: Int,
)

/** Fin de partie valable après un changement en cours de partie. */
@Entity(
    tableName = "counter_setup_changes",
    foreignKeys = [
        ForeignKey(
            entity = SetupChangeEntity::class,
            parentColumns = ["id"],
            childColumns = ["change_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class CounterSetupChangeEntity(
    @PrimaryKey @ColumnInfo(name = "change_id") val changeId: Long,
    @Embedded(prefix = "end_") val end: CounterEndColumns,
)

/** Points d'un joueur dans la saisie de la manche en cours, pas encore validée. */
@Entity(
    tableName = "counter_draft_scores",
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
data class CounterDraftScoreEntity(
    @ColumnInfo(name = "game_id") val gameId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
    val points: Int,
)
