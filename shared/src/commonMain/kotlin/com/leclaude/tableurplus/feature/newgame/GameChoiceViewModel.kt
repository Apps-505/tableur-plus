package com.leclaude.tableurplus.feature.newgame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.data.repository.PapayooRepository
import com.leclaude.tableurplus.data.repository.SkyjoRepository
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Jeu de la partie à préparer : celui de la partie utilisée en dernier, puis celui qu'on touche. */
class GameChoiceViewModel(papayooRepository: PapayooRepository, skyjoRepository: SkyjoRepository) : ViewModel() {

    private val _game = MutableStateFlow<PlayableGame?>(null)

    /** Null pendant la lecture des parties. */
    val game: StateFlow<PlayableGame?> = _game.asStateFlow()

    init {
        viewModelScope.launch {
            val papayoo = papayooRepository.observeGames().first().maxOfOrNull { it.lastActivityAt }
            val skyjo = skyjoRepository.observeGames().first().maxOfOrNull { it.lastActivityAt }
            val last = if ((skyjo ?: 0) > (papayoo ?: 0)) PlayableGame.SKYJO else PlayableGame.PAPAYOO
            _game.compareAndSet(null, last)
        }
    }

    fun select(game: PlayableGame) {
        _game.value = game
    }
}
