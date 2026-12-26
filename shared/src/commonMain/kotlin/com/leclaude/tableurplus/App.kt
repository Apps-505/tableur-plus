package com.leclaude.tableurplus

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.data.settings.ThemeMode
import com.leclaude.tableurplus.ui.icons.LocalPlayerIcons
import com.leclaude.tableurplus.ui.navigation.TableurPlusNavHost
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.koin.compose.viewmodel.koinViewModel

/**
 * Racine de l'interface, commune à l'appli Android et à la version web.
 * [onDarkTheme] : prévient la plateforme du thème affiché (couleur des icônes des barres du système).
 */
@Composable
fun App(onDarkTheme: (Boolean) -> Unit = {}) {
    val viewModel: MainViewModel = koinViewModel()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val playerIcons by viewModel.playerIcons.collectAsStateWithLifecycle()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    LaunchedEffect(darkTheme) { onDarkTheme(darkTheme) }
    TableurPlusTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalPlayerIcons provides playerIcons) { TableurPlusNavHost() }
    }
}
