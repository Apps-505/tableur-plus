package com.leclaude.tableurplus.di

import com.leclaude.tableurplus.MainViewModel
import com.leclaude.tableurplus.feature.history.HistoryViewModel
import com.leclaude.tableurplus.feature.home.HomeViewModel
import com.leclaude.tableurplus.feature.newgame.GameChoiceViewModel
import com.leclaude.tableurplus.feature.papayoo.editgame.EditGameViewModel
import com.leclaude.tableurplus.feature.papayoo.game.GameViewModel
import com.leclaude.tableurplus.feature.papayoo.newgame.NewGameViewModel
import com.leclaude.tableurplus.feature.papayoo.round.RoundEntryViewModel
import com.leclaude.tableurplus.feature.papayoo.round.RoundStartViewModel
import com.leclaude.tableurplus.feature.players.PlayersViewModel
import com.leclaude.tableurplus.feature.skyjo.editgame.SkyjoEditGameViewModel
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameViewModel
import com.leclaude.tableurplus.feature.skyjo.newgame.SkyjoNewGameViewModel
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** ViewModels des écrans. */
val viewModelModule = module {
    viewModelOf(::MainViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::HistoryViewModel)
    viewModelOf(::PlayersViewModel)
    viewModelOf(::GameChoiceViewModel)
    viewModelOf(::NewGameViewModel)
    viewModelOf(::GameViewModel)
    viewModelOf(::EditGameViewModel)
    viewModelOf(::RoundStartViewModel)
    viewModelOf(::RoundEntryViewModel)
    viewModelOf(::SkyjoNewGameViewModel)
    viewModelOf(::SkyjoGameViewModel)
    viewModelOf(::SkyjoEditGameViewModel)
    viewModelOf(::SkyjoRoundEntryViewModel)
}
