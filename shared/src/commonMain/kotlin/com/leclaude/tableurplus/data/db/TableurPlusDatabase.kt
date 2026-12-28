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
import com.leclaude.tableurplus.data.db.skyjo.SkyjoDao
import com.leclaude.tableurplus.data.db.skyjo.SkyjoDraftScoreEntity
import com.leclaude.tableurplus.data.db.skyjo.SkyjoGameEntity
import com.leclaude.tableurplus.data.db.skyjo.SkyjoRoundEntity
import com.leclaude.tableurplus.data.db.skyjo.SkyjoScoreEntity
import com.leclaude.tableurplus.data.db.skyjo.SkyjoSetupChangeEntity
import com.leclaude.tableurplus.data.db.skyjo.SkyjoUsedKitEntity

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
        SeriesEntity::class,
        SeriesGameEntity::class,
        SkyjoDraftScoreEntity::class,
        SkyjoGameEntity::class,
        SkyjoRoundEntity::class,
        SkyjoScoreEntity::class,
        SkyjoSetupChangeEntity::class,
        SkyjoUsedKitEntity::class,
    ],
    version = 7,
    // Version 2 : tables du Papayoo ; version 3 : tables du Skyjo ; version 4 : réglages de la sauvegarde ;
    // version 5 : variante « Moi d'abord » du Skyjo ; version 6 : séries ;
    // version 7 : variante « Vengeance » du Papayoo.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
    ],
    exportSchema = true,
)
@ConstructedBy(TableurPlusDatabaseConstructor::class)
abstract class TableurPlusDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao

    abstract fun gameDao(): GameDao

    abstract fun seriesDao(): SeriesDao

    abstract fun papayooDao(): PapayooDao

    abstract fun skyjoDao(): SkyjoDao

    abstract fun settingsDao(): SettingsDao

    companion object {
        const val NAME = "tableur-plus.db"
    }
}

/** Constructeur de la base, généré par Room pour chaque plateforme. */
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect") // Room écrit les implémentations.
expect object TableurPlusDatabaseConstructor : RoomDatabaseConstructor<TableurPlusDatabase> {
    override fun initialize(): TableurPlusDatabase
}
