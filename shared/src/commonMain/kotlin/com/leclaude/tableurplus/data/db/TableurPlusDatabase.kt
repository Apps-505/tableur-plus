package com.leclaude.tableurplus.data.db

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor

/**
 * Base de l'application, commune à tous les jeux. Toute modification du schéma incrémente [version] et fournit une
 * migration, testée à partir des schémas exportés dans `shared/schemas/`.
 */
@Database(
    entities = [
        PlayerEntity::class,
        GameEntity::class,
        GamePlayerEntity::class,
        RoundEntity::class,
        SetupChangeEntity::class,
        SetupChangePlayerEntity::class,
        AppSettingsEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@ConstructedBy(TableurPlusDatabaseConstructor::class)
abstract class TableurPlusDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao

    abstract fun gameDao(): GameDao

    abstract fun settingsDao(): SettingsDao

    companion object {
        const val NAME = "tableur-plus.db"
    }
}

/** Constructeur de la base, généré par Room pour chaque plateforme. */
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object TableurPlusDatabaseConstructor : RoomDatabaseConstructor<TableurPlusDatabase> {
    override fun initialize(): TableurPlusDatabase
}
