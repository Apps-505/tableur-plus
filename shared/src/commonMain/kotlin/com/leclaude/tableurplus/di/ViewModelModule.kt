package com.leclaude.tableurplus.di

import com.leclaude.tableurplus.MainViewModel
import com.leclaude.tableurplus.feature.achievements.AchievementsViewModel
import com.leclaude.tableurplus.feature.achievements.GameAchievementsViewModel
import com.leclaude.tableurplus.feature.backup.BackupViewModel
import com.leclaude.tableurplus.feature.backup.EndOfGameBackupViewModel
import com.leclaude.tableurplus.feature.backup.GameBackupViewModel
import com.leclaude.tableurplus.feature.counter.editgame.CounterEditGameViewModel
import com.leclaude.tableurplus.feature.counter.form.CounterFormViewModel
import com.leclaude.tableurplus.feature.counter.game.CounterGameViewModel
import com.leclaude.tableurplus.feature.counter.newgame.CounterNewGameViewModel
import com.leclaude.tableurplus.feature.counter.round.CounterRoundEntryViewModel
import com.leclaude.tableurplus.feature.history.HistoryViewModel
import com.leclaude.tableurplus.feature.home.HomeViewModel
import com.leclaude.tableurplus.feature.newgame.GameChoiceViewModel
import com.leclaude.tableurplus.feature.papayoo.editgame.PapayooEditGameViewModel
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameViewModel
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGameViewModel
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryViewModel
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartViewModel
import com.leclaude.tableurplus.feature.platform.PlatformViewModel
import com.leclaude.tableurplus.feature.players.PlayersViewModel
import com.leclaude.tableurplus.feature.ranking.RankingViewModel
import com.leclaude.tableurplus.feature.series.GameSeriesViewModel
import com.leclaude.tableurplus.feature.series.SeriesViewModel
import com.leclaude.tableurplus.feature.settings.SettingsViewModel
import com.leclaude.tableurplus.feature.skullking.game.SkullKingGameViewModel
import com.leclaude.tableurplus.feature.skullking.newgame.SkullKingNewGameViewModel
import com.leclaude.tableurplus.feature.skullking.round.SkullKingRoundEntryViewModel
import com.leclaude.tableurplus.feature.skyjo.editgame.SkyjoEditGameViewModel
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameViewModel
import com.leclaude.tableurplus.feature.skyjo.newgame.SkyjoNewGameViewModel
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryViewModel
import com.leclaude.tableurplus.feature.stats.CompareStatsViewModel
import com.leclaude.tableurplus.feature.stats.PlayerStatsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** ViewModels des écrans. */
val viewModelModule = module {
    viewModelOf(::MainViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::BackupViewModel)
    viewModelOf(::GameBackupViewModel)
    viewModelOf(::PlatformViewModel)
    viewModelOf(::EndOfGameBackupViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::HistoryViewModel)
    viewModelOf(::SeriesViewModel)
    viewModelOf(::GameSeriesViewModel)
    viewModelOf(::PlayersViewModel)
    viewModelOf(::PlayerStatsViewModel)
    viewModelOf(::CompareStatsViewModel)
    viewModelOf(::AchievementsViewModel)
    viewModelOf(::GameAchievementsViewModel)
    viewModelOf(::RankingViewModel)
    viewModelOf(::GameChoiceViewModel)
    viewModelOf(::PapayooNewGameViewModel)
    viewModelOf(::PapayooGameViewModel)
    viewModelOf(::PapayooEditGameViewModel)
    viewModelOf(::PapayooRoundStartViewModel)
    viewModelOf(::PapayooRoundEntryViewModel)
    viewModelOf(::SkyjoNewGameViewModel)
    viewModelOf(::SkyjoGameViewModel)
    viewModelOf(::SkyjoEditGameViewModel)
    viewModelOf(::SkyjoRoundEntryViewModel)
    viewModelOf(::CounterNewGameViewModel)
    viewModelOf(::CounterFormViewModel)
    viewModelOf(::CounterGameViewModel)
    viewModelOf(::CounterEditGameViewModel)
    viewModelOf(::CounterRoundEntryViewModel)
    viewModelOf(::SkullKingNewGameViewModel)
    viewModelOf(::SkullKingGameViewModel)
    viewModelOf(::SkullKingRoundEntryViewModel)
}
