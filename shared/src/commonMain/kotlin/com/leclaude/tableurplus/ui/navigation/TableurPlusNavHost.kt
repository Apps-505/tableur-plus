package com.leclaude.tableurplus.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.history.HistoryRoute
import com.leclaude.tableurplus.feature.home.HomeRoute
import com.leclaude.tableurplus.feature.newgame.NewGameRoute
import com.leclaude.tableurplus.feature.papayoo.editgame.PapayooEditGameRoute
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameRoute
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryRoute
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartRoute
import com.leclaude.tableurplus.feature.platform.UpdateBannerHost
import com.leclaude.tableurplus.feature.players.PlayersRoute
import com.leclaude.tableurplus.feature.ranking.RankingRoute
import com.leclaude.tableurplus.feature.series.SeriesRoute
import com.leclaude.tableurplus.feature.skyjo.editgame.SkyjoEditGameRoute
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameRoute
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryRoute
import com.leclaude.tableurplus.feature.stats.CompareStatsRoute
import com.leclaude.tableurplus.feature.stats.PlayerStatsRoute
import com.leclaude.tableurplus.feature.stats.StatsArguments
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.ic_history
import com.leclaude.tableurplus.resources.ic_home
import com.leclaude.tableurplus.resources.ic_players
import com.leclaude.tableurplus.resources.nav_history
import com.leclaude.tableurplus.resources.nav_home
import com.leclaude.tableurplus.resources.nav_players
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import kotlin.Long
import kotlin.Unit
import kotlin.reflect.KClass

/** Écran d'une partie, selon le jeu. */
private fun gameDestination(game: PlayableGame, gameId: Long): Any = when (game) {
    PlayableGame.PAPAYOO -> PapayooGameDestination(gameId)
    PlayableGame.SKYJO -> SkyjoGameDestination(gameId)
}

/** Onglets de la barre du bas, affichée sur ces seuls écrans. */
enum class TopLevel(val route: Any, val routeClass: KClass<*>, val label: StringResource, val icon: DrawableResource) {
    HOME(HomeDestination, HomeDestination::class, Res.string.nav_home, Res.drawable.ic_home),
    HISTORY(HistoryDestination, HistoryDestination::class, Res.string.nav_history, Res.drawable.ic_history),
    PLAYERS(PlayersDestination, PlayersDestination::class, Res.string.nav_players, Res.drawable.ic_players),
}

/** Écrans de saisie : la nouvelle version y attend, car recharger la page effacerait la saisie. */
private val entryScreens = listOf(
    NewGameDestination::class,
    PapayooRoundStartDestination::class,
    PapayooRoundEntryDestination::class,
    PapayooEditGameDestination::class,
    SkyjoRoundEntryDestination::class,
    SkyjoEditGameDestination::class,
)

/** Largeur maximale du contenu : sur grand écran (navigateur, tablette), les écrans restent lisibles et centrés. */
private val MaxContentWidth = 640.dp

/** [onNavHostReady] : appelé une fois les écrans déclarés (la version web y relie l'historique du navigateur). */
@Composable
fun TableurPlusNavHost(modifier: Modifier = Modifier, onNavHostReady: suspend (NavController) -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = TopLevel.entries.find { backStackEntry?.destination?.hasRoute(it.routeClass) == true }
    Scaffold(
        modifier = modifier,
        bottomBar = { current?.let { BottomBar(selected = it, onSelect = navController::openTab) } },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (entryScreens.none { backStackEntry?.destination?.hasRoute(it) == true }) {
                UpdateBannerHost(Modifier.widthIn(max = MaxContentWidth))
            }
            NavHost(
                navController = navController,
                startDestination = HomeDestination,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = MaxContentWidth)
                    .fillMaxSize(),
            ) {
                topLevelScreens(navController)
                papayooScreens(navController)
                skyjoScreens(navController)
            }
            LaunchedEffect(navController) { onNavHostReady(navController) }
        }
    }
}

private fun NavGraphBuilder.topLevelScreens(navController: NavHostController) {
    // Statistiques d'un joueur, ouvertes sur un jeu ; null : tous les jeux.
    val openPlayer = { player: PlayerId, game: PlayableGame? ->
        navController.navigate(PlayerStatsDestination(player.value, StatsArguments.of(game)))
    }
    composable<HomeDestination> {
        HomeRoute(
            onNewGame = { navController.navigate(NewGameDestination()) },
            onOpenGame = { game, gameId -> navController.navigate(gameDestination(game, gameId)) },
            onReplay = navController::replay,
        )
    }
    composable<HistoryDestination> {
        HistoryRoute(
            onOpenGame = { game, gameId -> navController.navigate(gameDestination(game, gameId)) },
            onOpenSeries = navController::openSeries,
            onReplay = navController::replay,
        )
    }
    composable<SeriesDestination> { entry ->
        val seriesId = entry.toRoute<SeriesDestination>().seriesId
        SeriesRoute(
            onBack = { navController.popBackStack() },
            onNextGame = { navController.navigate(NewGameDestination(seriesId)) },
            onOpenGame = { game, gameId -> navController.navigate(gameDestination(game, gameId)) },
        )
    }
    composable<PlayersDestination> {
        PlayersRoute(
            onOpenStats = { navController.navigate(PlayerStatsDestination(it.value)) },
            onOpenRanking = { navController.navigate(RankingDestination) },
        )
    }
    composable<RankingDestination> {
        RankingRoute(onBack = { navController.popBackStack() }, onOpenPlayer = openPlayer)
    }
    composable<PlayerStatsDestination> { PlayerStatsRoute(onBack = { navController.popBackStack() }) }
    composable<CompareStatsDestination> {
        CompareStatsRoute(onBack = { navController.popBackStack() }, onOpenPlayer = openPlayer)
    }
    composable<NewGameDestination> {
        NewGameRoute(
            onBack = { navController.popBackStack() },
            onGameCreated = { game, gameId ->
                navController.navigate(gameDestination(game, gameId)) { popUpTo(HomeDestination) }
            },
        )
    }
}

private fun NavGraphBuilder.papayooScreens(navController: NavHostController) {
    composable<PapayooGameDestination> { entry ->
        val gameId = entry.toRoute<PapayooGameDestination>().gameId
        PapayooGameRoute(
            onBack = { navController.popBackStack() },
            onNextRound = { navController.navigate(PapayooRoundStartDestination(gameId)) },
            onEditLastRound = { navController.navigate(PapayooRoundEntryDestination(gameId, correction = true)) },
            onEditGame = { navController.navigate(PapayooEditGameDestination(gameId)) },
            // La copie remplace l'originale : Retour revient à l'écran d'où la partie a été ouverte.
            onOpenCopy = { copyId ->
                navController.navigate(PapayooGameDestination(copyId)) {
                    popUpTo(PapayooGameDestination(gameId)) { inclusive = true }
                }
            },
            onHome = navController::backToHome,
            onReplay = { navController.replay(PlayableGame.PAPAYOO, gameId) },
            onOpenStats = { navController.navigate(CompareStatsDestination(PlayableGame.PAPAYOO.name, gameId)) },
            onOpenSeries = navController::openSeries,
        )
    }
    composable<PapayooEditGameDestination> { PapayooEditGameRoute(onBack = { navController.popBackStack() }) }
    composable<PapayooRoundStartDestination> { entry ->
        val gameId = entry.toRoute<PapayooRoundStartDestination>().gameId
        PapayooRoundStartRoute(
            onBack = { navController.popBackStack() },
            onContinue = { navController.navigate(PapayooRoundEntryDestination(gameId)) },
        )
    }
    composable<PapayooRoundEntryDestination> { entry ->
        val gameId = entry.toRoute<PapayooRoundEntryDestination>().gameId
        PapayooRoundEntryRoute(
            onBack = { navController.popBackStack() },
            onSaved = { navController.backToGame(PapayooGameDestination(gameId)) },
        )
    }
}

private fun NavGraphBuilder.skyjoScreens(navController: NavHostController) {
    composable<SkyjoGameDestination> { entry ->
        val gameId = entry.toRoute<SkyjoGameDestination>().gameId
        SkyjoGameRoute(
            onBack = { navController.popBackStack() },
            onEnterRound = { navController.navigate(SkyjoRoundEntryDestination(gameId)) },
            onCorrectLastRound = { navController.navigate(SkyjoRoundEntryDestination(gameId, correction = true)) },
            onEditGame = { navController.navigate(SkyjoEditGameDestination(gameId)) },
            // La copie remplace l'originale : Retour revient à l'écran d'où la partie a été ouverte.
            onOpenCopy = { copyId ->
                navController.navigate(SkyjoGameDestination(copyId)) {
                    popUpTo(SkyjoGameDestination(gameId)) { inclusive = true }
                }
            },
            onHome = navController::backToHome,
            onReplay = { navController.replay(PlayableGame.SKYJO, gameId) },
            onOpenStats = { navController.navigate(CompareStatsDestination(PlayableGame.SKYJO.name, gameId)) },
            onOpenSeries = navController::openSeries,
        )
    }
    composable<SkyjoEditGameDestination> { SkyjoEditGameRoute(onBack = { navController.popBackStack() }) }
    composable<SkyjoRoundEntryDestination> { entry ->
        val gameId = entry.toRoute<SkyjoRoundEntryDestination>().gameId
        SkyjoRoundEntryRoute(
            onBack = { navController.popBackStack() },
            onSaved = { navController.backToGame(SkyjoGameDestination(gameId)) },
        )
    }
}

/** Ouvre une série ; venu de cette même série, y retourne au lieu de l'empiler encore. */
private fun NavHostController.openSeries(seriesId: Long) {
    val series = SeriesDestination(seriesId)
    if (!popBackStack(series, inclusive = false)) navigate(series)
}

/** « Rejouer » : « Nouvelle partie » avec les joueurs, les réglages et les séries d'une partie terminée. */
private fun NavHostController.replay(game: PlayableGame, gameId: Long) =
    navigate(NewGameDestination(game = game.name, gameId = gameId))

/** « Accueil » d'une partie terminée : ferme tous les écrans ouverts depuis l'accueil. */
private fun NavHostController.backToHome() {
    // Page rechargée sur la partie (version web) : l'accueil peut manquer dans la pile.
    if (!popBackStack(HomeDestination, inclusive = false)) {
        navigate(HomeDestination) { popUpTo(graph.id) { inclusive = true } }
    }
}

/** Revient à la partie après la validation d'une manche. */
private fun NavHostController.backToGame(game: Any) {
    // Page rechargée sur cet écran (version web) : la partie n'est pas dans la pile, il faut l'ouvrir.
    if (!popBackStack(game, inclusive = false)) navigate(game) { popUpTo(HomeDestination) }
}

private fun NavHostController.openTab(tab: TopLevel) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
