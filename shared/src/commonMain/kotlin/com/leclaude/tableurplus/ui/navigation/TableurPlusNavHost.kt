package com.leclaude.tableurplus.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.leclaude.tableurplus.feature.home.WelcomeScreen
import com.leclaude.tableurplus.feature.players.PlayersRoute
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.ic_home
import com.leclaude.tableurplus.resources.ic_players
import com.leclaude.tableurplus.resources.nav_home
import com.leclaude.tableurplus.resources.nav_players
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import kotlin.reflect.KClass

/** Destinations de l'application. Leur nom de série sera l'adresse affichée par le navigateur (version web). */
@Serializable
@SerialName("accueil")
data object HomeDestination

@Serializable
@SerialName("joueurs")
data object PlayersDestination

/** Onglets de la barre du bas, affichée sur ces seuls écrans. */
enum class TopLevel(val route: Any, val routeClass: KClass<*>, val label: StringResource, val icon: DrawableResource) {
    HOME(HomeDestination, HomeDestination::class, Res.string.nav_home, Res.drawable.ic_home),
    PLAYERS(PlayersDestination, PlayersDestination::class, Res.string.nav_players, Res.drawable.ic_players),
}

/** Largeur maximale du contenu : sur grand écran (navigateur, tablette), les écrans restent lisibles et centrés. */
private val MaxContentWidth = 640.dp

@Composable
fun TableurPlusNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = TopLevel.entries.find { backStackEntry?.destination?.hasRoute(it.routeClass) == true }
    Scaffold(
        modifier = modifier,
        bottomBar = { current?.let { BottomBar(selected = it, onSelect = navController::openTab) } },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            NavHost(
                navController = navController,
                startDestination = HomeDestination,
                modifier = Modifier
                    .widthIn(max = MaxContentWidth)
                    .fillMaxSize(),
            ) {
                composable<HomeDestination> { WelcomeScreen() }
                composable<PlayersDestination> { PlayersRoute() }
            }
        }
    }
}

private fun NavHostController.openTab(tab: TopLevel) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
