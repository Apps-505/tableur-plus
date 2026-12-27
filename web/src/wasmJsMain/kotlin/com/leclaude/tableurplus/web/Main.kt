package com.leclaude.tableurplus.web

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.window.ComposeViewport
import androidx.navigation.ExperimentalBrowserHistoryApi
import androidx.navigation.bindToBrowserNavigation
import com.leclaude.tableurplus.App
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.di.repositoryModule
import com.leclaude.tableurplus.di.viewModelModule
import com.leclaude.tableurplus.feature.startup.DatabaseGate
import com.leclaude.tableurplus.platform.tableurPlusWeb
import com.leclaude.tableurplus.web.resources.Res
import com.leclaude.tableurplus.web.resources.symbols
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.configureWebResources
import org.jetbrains.compose.resources.preloadFont
import org.koin.core.context.startKoin

/**
 * Point d'entrée de la version web : injection de dépendances, puis l'interface commune ([App]), ou un message si la
 * base ne s'ouvre pas ([DatabaseGate]) ; « Réessayer » recharge la page, seul moyen de relancer le worker de SQLite.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalBrowserHistoryApi::class, ExperimentalResourceApi::class)
fun main() {
    // Textes, polices et images de la version de cette page, même si une nouvelle s'installe pendant ce temps (sw.js).
    configureWebResources { resourcePathMapping { path -> "./$path?v=${tableurPlusWeb.siteVersion}" } }
    val koin = startKoin { modules(webDataModule, repositoryModule, viewModelModule) }.koin
    val body = document.body ?: return
    ComposeViewport(body) {
        WithSymbolFont {
            DatabaseGate(
                open = { koin.get<TableurPlusDatabase>().settingsDao().get() },
                onRetry = { window.location.reload() },
            ) {
                // Boutons Précédent/Suivant du navigateur et adresse (#skyjo/12) reliés à la navigation de l'appli.
                App(onNavHostReady = { it.bindToBrowserNavigation() })
            }
        }
    }
    document.getElementById("loading")?.remove()
}

/**
 * Le navigateur ne fournit pas de police de secours à Compose : les symboles absents des polices de l'appli
 * (♠ ♦ ♣) s'afficheraient en carrés vides. Une police de symboles est donc préchargée avant l'interface.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun WithSymbolFont(content: @Composable () -> Unit) {
    val symbols by preloadFont(Res.font.symbols)
    val resolver = LocalFontFamilyResolver.current
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(symbols) {
        symbols?.let {
            resolver.preload(FontFamily(it))
            ready = true
        }
    }
    if (ready) content()
}
