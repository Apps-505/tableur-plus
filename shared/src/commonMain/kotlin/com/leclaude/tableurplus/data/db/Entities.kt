package com.leclaude.tableurplus.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

// Tables communes à tous les jeux. Ce qui est propre à un jeu (réglages, scores) va dans des tables à son nom, qui
// référencent celles-ci : docs/adr/0002-base-commune.md.

/** Joueur, commun à tous les jeux. */
@Entity(tableName = "players", indices = [Index(value = ["name_key"], unique = true)])
data class PlayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Clé d'unicité du nom (`PlayerNames.key`). */
    @ColumnInfo(name = "name_key") val nameKey: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    /** Identifiant de l'icône (catalogue `PlayerIcons`). */
    val icon: String,
)

/** Partie d'un jeu quelconque. */
@Entity(
    tableName = "games",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["source_game_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("source_game_id")],
)
data class GameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Jeu (`GameType.code`). */
    val type: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    /** Dernière utilisation (millisecondes) : la plus récente est la partie en cours. */
    @ColumnInfo(name = "last_activity_at") val lastActivityAt: Long,
    @ColumnInfo(name = "finished_at") val finishedAt: Long? = null,
    @ColumnInfo(name = "finished_manually") val finishedManually: Boolean = false,
    /** Partie d'origine d'une copie. */
    @ColumnInfo(name = "source_game_id") val sourceGameId: Long? = null,
)

/** Place d'un joueur autour de la table : `seat` croît dans le sens des aiguilles d'une montre. */
@Entity(
    tableName = "game_players",
    primaryKeys = ["game_id", "seat"],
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
    indices = [Index(value = ["game_id", "player_id"], unique = true), Index("player_id")],
)
data class GamePlayerEntity(
    @ColumnInfo(name = "game_id") val gameId: Long,
    val seat: Int,
    @ColumnInfo(name = "player_id") val playerId: Long,
)

/** Manche terminée ; ses scores sont dans les tables du jeu. */
@Entity(
    tableName = "rounds",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["game_id", "number"], unique = true)],
)
data class RoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "game_id") val gameId: Long,
    val number: Int,
    /** Manche reprise de la partie d'origine d'une copie : pas comptée deux fois dans les statistiques. */
    val inherited: Boolean = false,
)

/**
 * Changement de paramètres d'une partie commencée, valable à partir de la manche `before_round`. Les joueurs présents
 * ensuite sont dans `setup_change_players`, sauf pour un compteur, dont les joueurs ne changent pas ; les réglages sont
 * dans les tables du jeu.
 */
@Entity(
    tableName = "setup_changes",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["game_id", "before_round"], unique = true)],
)
data class SetupChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "game_id") val gameId: Long,
    @ColumnInfo(name = "before_round") val beforeRound: Int,
)

/** Joueur présent après un changement, à sa place autour de la table ; `arrival_score` s'il arrive ou revient. */
@Entity(
    tableName = "setup_change_players",
    primaryKeys = ["change_id", "seat"],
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
            childColumns = ["player_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["change_id", "player_id"], unique = true), Index("player_id")],
)
data class SetupChangePlayerEntity(
    @ColumnInfo(name = "change_id") val changeId: Long,
    val seat: Int,
    @ColumnInfo(name = "player_id") val playerId: Long,
    @ColumnInfo(name = "arrival_score") val arrivalScore: Int? = null,
)

/** Série de parties d'un jeu, dont les scores se cumulent (docs/adr/0005-series.md). */
@Entity(tableName = "series", indices = [Index(value = ["type", "counter_id", "name_key"], unique = true)])
data class SeriesEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Jeu de toutes ses parties (`GameType.code`). */
    val type: String,
    /** Compteur de toutes ses parties ; [NO_COUNTER] pour les autres jeux, car null ne serait jamais en double. */
    @ColumnInfo(name = "counter_id", defaultValue = "0") val counterId: Long = NO_COUNTER,
    val name: String,
    /** Clé d'unicité du nom (`PlayerNames.key`). */
    @ColumnInfo(name = "name_key") val nameKey: String,
)

/** Partie d'une série ; elle peut être dans plusieurs. */
@Entity(
    tableName = "series_games",
    primaryKeys = ["series_id", "game_id"],
    foreignKeys = [
        ForeignKey(
            entity = SeriesEntity::class,
            parentColumns = ["id"],
            childColumns = ["series_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("game_id")],
)
data class SeriesGameEntity(
    @ColumnInfo(name = "series_id") val seriesId: Long,
    @ColumnInfo(name = "game_id") val gameId: Long,
)

/** Une seule ligne (id 0) : réglages de l'application. */
@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    /** Thème choisi (`ThemeMode`) ; null : suivre le téléphone. */
    @ColumnInfo(name = "theme_mode") val themeMode: String? = null,
    /** Fichier de la sauvegarde automatique ; null : pas encore choisi. */
    @ColumnInfo(name = "auto_backup_uri") val autoBackupUri: String? = null,
    /** Dernière écriture réussie dans ce fichier. */
    @ColumnInfo(name = "auto_backup_at") val autoBackupAt: Long? = null,
    /** Dernière sauvegarde, automatique ou non. */
    @ColumnInfo(name = "last_backup_at") val lastBackupAt: Long? = null,
    /** Rappel de sauvegarde reporté jusqu'à cette date. */
    @ColumnInfo(name = "reminder_snoozed_until") val reminderSnoozedUntil: Long? = null,
    /** La proposition de restauration au premier lancement a reçu une réponse. */
    @ColumnInfo(name = "restore_offer_done", defaultValue = "0") val restoreOfferDone: Boolean = false,
)

/** Compteur d'une série dont le jeu n'en a pas. */
const val NO_COUNTER = 0L

/** Identifiant des tables qui n'ont qu'une ligne. */
const val SINGLE_ROW_ID = 0
