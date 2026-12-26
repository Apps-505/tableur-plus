package com.leclaude.tableurplus.di

import com.leclaude.tableurplus.MainViewModel
import com.leclaude.tableurplus.feature.home.HomeViewModel
import com.leclaude.tableurplus.feature.newgame.NewGameViewModel
import com.leclaude.tableurplus.feature.papayoo.editgame.EditGameViewModel
import com.leclaude.tableurplus.feature.papayoo.game.GameViewModel
import com.leclaude.tableurplus.feature.papayoo.round.RoundEntryViewModel
import com.leclaude.tableurplus.feature.papayoo.round.RoundStartViewModel
import com.leclaude.tableurplus.feature.players.PlayersViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** ViewModels des écrans. */
val viewModelModule = module {
    viewModelOf(::MainViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::PlayersViewModel)
    viewModelOf(::NewGameViewModel)
    viewModelOf(::GameViewModel)
    viewModelOf(::EditGameViewModel)
    viewModelOf(::RoundStartViewModel)
    viewModelOf(::RoundEntryViewModel)
}
