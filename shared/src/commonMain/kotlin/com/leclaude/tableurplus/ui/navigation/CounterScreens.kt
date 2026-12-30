package com.leclaude.tableurplus.ui.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.leclaude.tableurplus.feature.counter.editgame.CounterEditGameRoute
import com.leclaude.tableurplus.feature.counter.game.CounterGameRoute
import com.leclaude.tableurplus.feature.counter.round.CounterRoundEntryRoute
import com.leclaude.tableurplus.ui.games.PlayableGame

/** Écrans d'une partie, communs à tous les compteurs. */
internal fun NavGraphBuilder.counterScreens(navController: NavHostController) {
    composable<CounterGameDestination> { entry ->
        val gameId = entry.toRoute<CounterGameDestination>().gameId
        CounterGameRoute(
            onBack = { navController.popBackStack() },
            onEnterRound = { navController.navigate(CounterRoundEntryDestination(gameId)) },
            onCorrectLastRound = { navController.navigate(CounterRoundEntryDestination(gameId, correction = true)) },
            onEditGame = { navController.navigate(CounterEditGameDestination(gameId)) },
            // La copie remplace l'originale : Retour revient à l'écran d'où la partie a été ouverte.
            onOpenCopy = { copyId ->
                navController.navigate(CounterGameDestination(copyId)) {
                    popUpTo(CounterGameDestination(gameId)) { inclusive = true }
                }
            },
            onHome = navController::backToHome,
            onReplay = { navController.replay(PlayableGame.COUNTER, gameId) },
            onOpenStats = { navController.navigate(CompareStatsDestination(PlayableGame.COUNTER.name, gameId)) },
            onOpenSeries = navController::openSeries,
        )
    }
    composable<CounterEditGameDestination> { CounterEditGameRoute(onBack = { navController.popBackStack() }) }
    composable<CounterRoundEntryDestination> { entry ->
        val gameId = entry.toRoute<CounterRoundEntryDestination>().gameId
        CounterRoundEntryRoute(
            onBack = { navController.popBackStack() },
            onSaved = { navController.backToGame(CounterGameDestination(gameId)) },
        )
    }
}
