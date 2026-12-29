package com.leclaude.tableurplus.feature.achievements

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.domain.achievements.PlayerAchievements
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Succès obtenu à la partie ouverte par [player]. [colorIndex] : sa couleur dans la partie ; [step] : palier. */
data class EarnedAchievementUi(
    val player: PlayerId,
    val name: String,
    val colorIndex: Int,
    val achievement: Achievement,
    val step: Int,
)

/** Succès que la partie ouverte a fait obtenir, quel que soit son jeu ; aucun tant qu'elle est en cours. */
class GameAchievementsViewModel(
    savedStateHandle: SavedStateHandle,
    allGamesRepository: AllGamesRepository,
    playerRepository: PlayerRepository,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }

    val earned: StateFlow<List<EarnedAchievementUi>> =
        combine(allGamesRepository.observeGames(), playerRepository.observePlayers()) { games, players ->
            earned(gameId, games, players)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val GAME_ID = "gameId"
        private const val STOP_TIMEOUT_MS = 5_000L

        /** Dans l'ordre du classement, les joueurs partis en dernier ; le plus haut palier si plusieurs sont passés. */
        fun earned(gameId: Long, games: List<SavedGame>, players: List<Player>): List<EarnedAchievementUi> {
            val game = games.find { it.id == gameId && it.finishedAt != null } ?: return emptyList()
            val names = players.associate { it.id to it.name }
            return game.allPlayers.sortedBy { game.places[it] ?: Int.MAX_VALUE }.flatMap { player ->
                PlayerAchievements.of(player, games).unlocks
                    .filter { it.gameId == gameId }
                    .associate { it.achievement to it.step }
                    .map { (achievement, step) ->
                        EarnedAchievementUi(
                            player = player,
                            name = names[player].orEmpty(),
                            colorIndex = game.allPlayers.indexOf(player),
                            achievement = achievement,
                            step = step,
                        )
                    }
            }
        }
    }
}
