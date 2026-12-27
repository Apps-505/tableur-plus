package com.leclaude.tableurplus.feature.papayoo.round

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.launchAction
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDeck
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Début de manche : chaque changement est enregistré aussitôt (saisie du début de manche). */
class PapayooRoundStartViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    private val papayooRepository: PapayooRepository,
    private val errors: ActionErrors,
) : ViewModel() {

    private val gameId: Long =
        requireNotNull(savedStateHandle.get<Long>(PapayooGameViewModel.GAME_ID)) { "gameId manquant" }

    /** Tirage du dé virtuel ; remplaçable dans les tests. */
    var random: Random = Random.Default

    val uiState: StateFlow<PapayooRoundStartUiState> =
        combine(papayooRepository.observeGame(gameId), playerRepository.observePlayers()) { game, players ->
            PapayooRoundStartUiState(loading = false, round = game?.let { PapayooRoundStartUiMapper.map(it, players) })
        }.stateIn(viewModelScope, SharingStarted.Eagerly, PapayooRoundStartUiState())

    /** Choisit la couleur du Papayoo ; toucher de nouveau la couleur choisie l'efface. */
    fun selectSuit(suit: PapayooSuit) = updateDraft { draft ->
        draft.copy(papayooSuit = if (draft.papayooSuit == suit) null else suit)
    }

    fun rollDie() = updateDraft { it.copy(papayooSuit = PapayooSuit.entries.random(random)) }

    /** Annonce de [player] ; null retire son pari. Une annonce hors de 0 à 250 est ignorée. */
    fun setBet(player: PlayerId, bet: Int?) = updateDraft { draft ->
        when {
            bet == null -> draft.copy(bets = draft.bets - player)
            bet in 0..PapayooDeck.ROUND_TOTAL -> draft.copy(bets = draft.bets + (player to bet))
            else -> draft
        }
    }

    private fun updateDraft(change: (PapayooRoundDraft) -> PapayooRoundDraft) {
        val round = uiState.value.round ?: return
        val updated = change(PapayooRoundDraft(papayooSuit = round.papayooSuit, bets = round.bets))
        launchAction(errors) { papayooRepository.saveDraft(gameId, updated) }
    }
}
