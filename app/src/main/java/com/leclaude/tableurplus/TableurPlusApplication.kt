package com.leclaude.tableurplus

import android.app.Application
import com.leclaude.tableurplus.data.di.dataModule
import com.leclaude.tableurplus.di.repositoryModule
import com.leclaude.tableurplus.di.viewModelModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/** Démarre l'injection de dépendances (Koin). */
class TableurPlusApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Robolectric recrée l'Application à chaque test dans le même processus : Koin n'est démarré qu'une fois.
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@TableurPlusApplication)
                modules(dataModule, repositoryModule, viewModelModule)
            }
        }
    }
}
