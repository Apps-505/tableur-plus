package com.leclaude.tableurplus.di

import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.SystemTimeSource
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.data.backup.DefaultBackupRepository
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.data.repository.DefaultCounterRepository
import com.leclaude.tableurplus.data.repository.DefaultGameRepository
import com.leclaude.tableurplus.data.repository.DefaultPapayooRepository
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.data.repository.DefaultSeriesRepository
import com.leclaude.tableurplus.data.repository.DefaultSkullKingRepository
import com.leclaude.tableurplus.data.repository.DefaultSkyjoRepository
import com.leclaude.tableurplus.data.settings.DefaultSettingsRepository
import com.leclaude.tableurplus.domain.backup.BackupRepository
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.GameRepository
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.repository.SkullKingRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.settings.SettingsRepository
import com.leclaude.tableurplus.feature.backup.BackupExporter
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * DAO, dépôts, horloge et signalement des échecs, communs aux plateformes. Chacune fournit en plus la base
 * [TableurPlusDatabase], les fichiers de sauvegarde ([BackupFileStore]) et la version de l'appli ([AppInfo]).
 */
val repositoryModule = module {
    single { get<TableurPlusDatabase>().playerDao() }
    single { get<TableurPlusDatabase>().gameDao() }
    single { get<TableurPlusDatabase>().seriesDao() }
    single { get<TableurPlusDatabase>().papayooDao() }
    single { get<TableurPlusDatabase>().skyjoDao() }
    single { get<TableurPlusDatabase>().counterDao() }
    single { get<TableurPlusDatabase>().skullKingDao() }
    single { get<TableurPlusDatabase>().settingsDao() }

    singleOf(::SystemTimeSource) { bind<TimeSource>() }
    singleOf(::DefaultPlayerRepository) { bind<PlayerRepository>() }
    singleOf(::DefaultGameRepository) { bind<GameRepository>() }
    singleOf(::DefaultSeriesRepository) { bind<SeriesRepository>() }
    singleOf(::DefaultPapayooRepository) { bind<PapayooRepository>() }
    singleOf(::DefaultSkyjoRepository) { bind<SkyjoRepository>() }
    singleOf(::DefaultCounterRepository) { bind<CounterRepository>() }
    singleOf(::DefaultSkullKingRepository) { bind<SkullKingRepository>() }
    singleOf(::DefaultAllGamesRepository) { bind<AllGamesRepository>() }
    singleOf(::DefaultSettingsRepository) { bind<SettingsRepository>() }
    singleOf(::DefaultBackupRepository) { bind<BackupRepository>() }
    singleOf(::BackupExporter)
    singleOf(::ActionErrors)
}
