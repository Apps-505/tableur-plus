package com.leclaude.tableurplus.di

import com.leclaude.tableurplus.MainViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** ViewModels des écrans. */
val viewModelModule = module {
    viewModelOf(::MainViewModel)
}
