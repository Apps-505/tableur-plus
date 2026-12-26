package com.leclaude.tableurplus.di

import com.leclaude.tableurplus.MainViewModel
import com.leclaude.tableurplus.feature.players.PlayersViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** ViewModels des écrans. */
val viewModelModule = module {
    viewModelOf(::MainViewModel)
    viewModelOf(::PlayersViewModel)
}
