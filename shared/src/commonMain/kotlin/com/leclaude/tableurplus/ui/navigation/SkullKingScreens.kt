package com.leclaude.tableurplus.ui.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.leclaude.tableurplus.feature.skullking.game.SkullKingGameRoute
import com.leclaude.tableurplus.feature.skullking.round.SkullKingRoundEntryRoute
import com.leclaude.tableurplus.ui.games.PlayableGame

/** Écrans d'une partie de Skull King ; ses paramètres ne se modifient pas. */
internal fun NavGraphBuilder.skullKingScreens(navController: NavHostController) {
    composable<SkullKingGameDestination> { entry ->
        val gameId = entry.toRoute<SkullKingGameDestination>().gameId
        SkullKingGameRoute(
            onBack = { navController.popBackStack() },
            onEnterRound = { navController.navigate(SkullKingRoundEntryDestination(gameId)) },
            onCorrectLastRound = { navController.navigate(SkullKingRoundEntryDestination(gameId, correction = true)) },
            // La copie remplace l'originale : Retour revient à l'écran d'où la partie a été ouverte.
            onOpenCopy = { copyId ->
                navController.navigate(SkullKingGameDestination(copyId)) {
                    popUpTo(SkullKingGameDestination(gameId)) { inclusive = true }
                }
            },
            onHome = navController::backToHome,
            onReplay = { navController.replay(PlayableGame.SKULL_KING, gameId) },
            onOpenStats = { navController.navigate(CompareStatsDestination(PlayableGame.SKULL_KING.name, gameId)) },
            onOpenSeries = navController::openSeries,
        )
    }
    composable<SkullKingRoundEntryDestination> { entry ->
        val gameId = entry.toRoute<SkullKingRoundEntryDestination>().gameId
        SkullKingRoundEntryRoute(
            onBack = { navController.popBackStack() },
            onSaved = { navController.backToGame(SkullKingGameDestination(gameId)) },
        )
    }
}
