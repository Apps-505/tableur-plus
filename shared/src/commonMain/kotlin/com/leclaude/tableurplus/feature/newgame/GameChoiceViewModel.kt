package com.leclaude.tableurplus.feature.newgame

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Jeu de la partie à préparer : celui de la partie qu'on vient de terminer, de la série dont on joue la « Partie
 * suivante », ou de la partie utilisée en dernier ; puis celui qu'on touche.
 */
class GameChoiceViewModel(
    savedStateHandle: SavedStateHandle,
    papayooRepository: PapayooRepository,
    skyjoRepository: SkyjoRepository,
    seriesRepository: SeriesRepository,
) : ViewModel() {

    private val _game = MutableStateFlow<PlayableGame?>(null)

    /** Null pendant la lecture des parties. */
    val game: StateFlow<PlayableGame?> = _game.asStateFlow()

    init {
        viewModelScope.launch {
            val papayoo = papayooRepository.observeGames().first().maxOfOrNull { it.lastActivityAt }
            val skyjo = skyjoRepository.observeGames().first().maxOfOrNull { it.lastActivityAt }
            val last = if ((skyjo ?: 0) > (papayoo ?: 0)) PlayableGame.SKYJO else PlayableGame.PAPAYOO
            val nextOf = savedStateHandle.get<Long>(NewGameSeries.SERIES_ID)
            val series = seriesRepository.observeSeries().first().firstOrNull { it.id == nextOf }
            val ofSeries = PlayableGame.entries.firstOrNull { it.type == series?.game }
            _game.compareAndSet(null, NewGameStart(savedStateHandle).game ?: ofSeries ?: last)
        }
    }

    fun select(game: PlayableGame) {
        _game.value = game
    }
}
