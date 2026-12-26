package com.leclaude.tableurplus.data.db

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.leclaude.tableurplus.data.db.papayoo.PapayooDao
import com.leclaude.tableurplus.data.db.papayoo.PapayooDraftBetEntity
import com.leclaude.tableurplus.data.db.papayoo.PapayooDraftScoreEntity
import com.leclaude.tableurplus.data.db.papayoo.PapayooGameEntity
import com.leclaude.tableurplus.data.db.papayoo.PapayooRoundEntity
import com.leclaude.tableurplus.data.db.papayoo.PapayooScoreEntity
import com.leclaude.tableurplus.data.db.papayoo.PapayooSetupChangeEntity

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
        PapayooGameEntity::class,
        PapayooRoundEntity::class,
        PapayooScoreEntity::class,
        PapayooSetupChangeEntity::class,
        PapayooDraftBetEntity::class,
        PapayooDraftScoreEntity::class,
    ],
    version = 2,
    // Version 2 : tables du Papayoo, sans changement des tables communes.
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
@ConstructedBy(TableurPlusDatabaseConstructor::class)
abstract class TableurPlusDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao

    abstract fun gameDao(): GameDao

    abstract fun papayooDao(): PapayooDao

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
