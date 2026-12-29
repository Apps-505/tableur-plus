package com.leclaude.tableurplus.ui.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.achievements.AchievementsRoute
import com.leclaude.tableurplus.feature.players.PlayersRoute
import com.leclaude.tableurplus.feature.ranking.RankingRoute
import com.leclaude.tableurplus.feature.stats.CompareStatsRoute
import com.leclaude.tableurplus.feature.stats.PlayerStatsRoute
import com.leclaude.tableurplus.feature.stats.StatsArguments
import com.leclaude.tableurplus.ui.games.PlayableGame

/** Écrans des joueurs : liste, classement, statistiques et succès. */
internal fun NavGraphBuilder.playerScreens(navController: NavHostController) {
    // Statistiques d'un joueur, ouvertes sur un jeu ; null : tous les jeux.
    val openPlayer = { player: PlayerId, game: PlayableGame? ->
        navController.navigate(PlayerStatsDestination(player.value, StatsArguments.of(game)))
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
    composable<PlayerStatsDestination> { entry ->
        val playerId = entry.toRoute<PlayerStatsDestination>().playerId
        PlayerStatsRoute(
            onBack = { navController.popBackStack() },
            onOpenAchievements = { navController.navigate(AchievementsDestination(playerId)) },
            onNewGame = { navController.navigate(NewGameDestination()) },
        )
    }
    composable<AchievementsDestination> {
        AchievementsRoute(
            onBack = { navController.popBackStack() },
            onNewGame = { navController.navigate(NewGameDestination()) },
        )
    }
    composable<CompareStatsDestination> {
        CompareStatsRoute(onBack = { navController.popBackStack() }, onOpenPlayer = openPlayer)
    }
}
