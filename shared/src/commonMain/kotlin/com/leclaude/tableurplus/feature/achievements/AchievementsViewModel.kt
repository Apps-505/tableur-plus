package com.leclaude.tableurplus.feature.achievements

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.domain.achievements.PlayerAchievements
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.feature.players.PlayerRowUi
import com.leclaude.tableurplus.feature.players.playerRows
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Page des succès d'un joueur. [player] : null pendant le chargement, ou s'il vient d'être supprimé. */
data class AchievementsUiState(
    val loading: Boolean = true,
    val now: Long = 0,
    val player: PlayerRowUi? = null,
    val achievements: AchievementsUi = AchievementsUi.NONE,
)

class AchievementsViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    allGamesRepository: AllGamesRepository,
    timeSource: TimeSource,
) : ViewModel() {

    private val playerId = PlayerId(requireNotNull(savedStateHandle.get<Long>(PLAYER_ID)) { "playerId manquant" })

    val uiState: StateFlow<AchievementsUiState> =
        combine(playerRepository.observePlayers(), allGamesRepository.observeGames()) { players, games ->
            AchievementsUiState(
                loading = false,
                now = timeSource.now(),
                player = playerRows(players.filter { it.id == playerId }, emptyMap()).firstOrNull(),
                achievements = AchievementsUi.of(PlayerAchievements.of(playerId, games)),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AchievementsUiState())

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val PLAYER_ID = "playerId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
