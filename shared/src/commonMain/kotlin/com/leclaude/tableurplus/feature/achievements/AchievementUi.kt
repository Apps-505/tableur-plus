package com.leclaude.tableurplus.feature.achievements

import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.domain.achievements.PlayerAchievements
import com.leclaude.tableurplus.ui.games.PlayableGame

/** Un succès pour un joueur. [dates] : date de chaque palier obtenu ; [count] : avancement vers le suivant. */
data class AchievementUi(val achievement: Achievement, val dates: List<Long>, val count: Int) {
    val earned: Boolean get() = dates.isNotEmpty()

    /** Dernier palier obtenu, 0 si aucun. */
    val step: Int get() = dates.size
}

/** Succès communs ([game] null) ou propres à un jeu. */
data class AchievementGroupUi(val game: PlayableGame?, val achievements: List<AchievementUi>) {
    val earned: Int get() = achievements.count { it.earned }
}

/** Tous les succès d'un joueur ; [latest] : les derniers obtenus, du plus récent au plus ancien. */
data class AchievementsUi(val groups: List<AchievementGroupUi>, val latest: List<AchievementUi>) {
    val earned: Int get() = groups.sumOf { it.earned }
    val total: Int get() = groups.sumOf { it.achievements.size }

    companion object {
        private const val LATEST = 5

        /** Rien d'obtenu. */
        val NONE: AchievementsUi by lazy { of(PlayerAchievements(emptyList(), emptyMap())) }

        fun of(player: PlayerAchievements): AchievementsUi {
            val all = Achievement.entries.associateWith { achievement ->
                AchievementUi(achievement, player.of(achievement).map { it.at }, player.counts[achievement] ?: 0)
            }
            val games = listOf(null) + PlayableGame.entries
            return AchievementsUi(
                groups = games
                    .map { game -> AchievementGroupUi(game, all.values.filter { it.achievement.game == game?.type }) }
                    // Pas de succès propre aux compteurs.
                    .filter { it.achievements.isNotEmpty() },
                latest = player.unlocks.asReversed().map { it.achievement }.distinct().take(LATEST).map(all::getValue),
            )
        }
    }
}
