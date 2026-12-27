package com.leclaude.tableurplus

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.settings.ThemeMode
import com.leclaude.tableurplus.feature.backup.EndOfGameBackupHost
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_failed
import com.leclaude.tableurplus.ui.icons.LocalPlayerIcons
import com.leclaude.tableurplus.ui.navigation.TableurPlusNavHost
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Place les messages (sauvegarde faite, action impossible) au-dessus de la barre du bas. */
private val SnackbarBottomOffset = 88.dp

/**
 * Racine de l'interface, commune à l'appli Android et à la version web : thème, navigation,
 * sauvegarde de fin de partie et message des actions qui ont échoué.
 * [onDarkTheme] : prévient la plateforme du thème affiché (couleur des icônes des barres du système).
 * [onNavHostReady] : voir [TableurPlusNavHost].
 */
@Composable
fun App(onDarkTheme: (Boolean) -> Unit = {}, onNavHostReady: suspend (NavController) -> Unit = {}) {
    val viewModel: MainViewModel = koinViewModel()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val playerIcons by viewModel.playerIcons.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    LaunchedEffect(darkTheme) { onDarkTheme(darkTheme) }
    val errors: ActionErrors = koinInject()
    val actionFailed = stringResource(Res.string.action_failed)
    LaunchedEffect(errors, actionFailed) { errors.events.collect { snackbar.showSnackbar(actionFailed) } }
    TableurPlusTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalPlayerIcons provides playerIcons) {
            Box(Modifier.fillMaxSize()) {
                TableurPlusNavHost(onNavHostReady = onNavHostReady)
                EndOfGameBackupHost(snackbar)
                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = SnackbarBottomOffset),
                )
            }
        }
    }
}
