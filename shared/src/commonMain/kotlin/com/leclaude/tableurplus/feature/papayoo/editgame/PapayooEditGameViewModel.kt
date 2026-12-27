package com.leclaude.tableurplus.feature.papayoo.editgame

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.trySave
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameViewModel
import com.leclaude.tableurplus.feature.players.nameErrorOf
import com.leclaude.tableurplus.feature.setup.movedTo
import com.leclaude.tableurplus.feature.setup.shifted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String

/** Écran « Modifier la partie » : la saisie reste locale jusqu'à l'enregistrement. */
class PapayooEditGameViewModel(
    savedStateHandle: SavedStateHandle,
    private val playerRepository: PlayerRepository,
    private val papayooRepository: PapayooRepository,
) : ViewModel() {

    private val gameId: Long =
        requireNotNull(savedStateHandle.get<Long>(PapayooGameViewModel.GAME_ID)) { "gameId manquant" }

    private val form = MutableStateFlow<PapayooEditGameForm?>(null)
    private val screen = MutableStateFlow(PapayooEditGameUiState(loading = false))
    private var game: PapayooSavedGame? = null

    val uiState: StateFlow<PapayooEditGameUiState> =
        combine(papayooRepository.observeGame(gameId), playerRepository.observePlayers(), form, screen) {
                current,
                known,
                currentForm,
                local,
            ->
            game = current
            if (current == null || currentForm == null) return@combine PapayooEditGameUiState(loading = true)
            local.copy(loading = false, edit = PapayooEditGameLogic.map(currentForm, current, known))
        }.stateIn(viewModelScope, SharingStarted.Eagerly, PapayooEditGameUiState())

    init {
        viewModelScope.launch {
            val current = papayooRepository.observeGame(gameId).first() ?: return@launch
            form.value = PapayooEditGameLogic.initialForm(current)
        }
    }

    fun seat(playerId: PlayerId) = updateForm { it.copy(seated = it.seated + playerId) }

    /** Retire un joueur ; s'il devait distribuer, le donneur est à choisir de nouveau. */
    fun unseat(playerId: PlayerId) = updateForm {
        it.copy(seated = it.seated - playerId, dealer = it.dealer.takeIf { dealer -> dealer != playerId })
    }

    /** Déplace [playerId] d'une place ([offset] = −1 vers le haut, +1 vers le bas). */
    fun shiftSeat(playerId: PlayerId, offset: Int) =
        updateForm { it.copy(seated = it.seated.shifted(playerId, offset)) }

    fun moveSeat(playerId: PlayerId, targetId: PlayerId) =
        updateForm { it.copy(seated = it.seated.movedTo(playerId, targetId)) }

    fun setArrival(playerId: PlayerId, text: String) = updateForm {
        it.copy(arrivals = it.arrivals + (playerId to text.filter(Char::isDigit).take(MAX_SCORE_DIGITS)))
    }

    fun setDealer(playerId: PlayerId) = updateForm { it.copy(dealer = playerId) }

    fun setRotation(rotation: PapayooDealerRotation) = updateForm { it.copy(rotation = rotation) }

    fun setTarget(text: String) = updateForm { it.copy(target = text.filter(Char::isDigit).take(MAX_SCORE_DIGITS)) }

    fun setVariantsEnabled(enabled: Boolean) = updateForm {
        it.copy(variantChoice = it.variantChoice.copy(enabled = enabled))
    }

    fun setVariants(variants: PapayooVariants) = updateForm {
        it.copy(variantChoice = it.variantChoice.copy(variants = variants))
    }

    fun showNewPlayerDialog(show: Boolean) = screen.update { it.copy(newPlayerDialog = show, nameError = null) }

    /** Crée le joueur et le fait arriver dans la partie ; en cas d'erreur, la fenêtre reste ouverte. */
    fun addNewPlayer(name: String, icon: String? = null) {
        viewModelScope.launch {
            playerRepository.addPlayer(name, icon)
                .onSuccess { player ->
                    seat(player.id)
                    screen.update { it.copy(newPlayerDialog = false, nameError = null) }
                }
                .onFailure { error ->
                    screen.update { it.copy(nameError = nameErrorOf(error)) }
                }
        }
    }

    /** Enregistre la modification ; l'écran se ferme ensuite, ou garde la saisie et prévient en cas d'échec. */
    fun save() {
        val current = game ?: return
        val edit = form.value?.let { PapayooEditGameLogic.toEdit(it, current) } ?: return
        screen.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            val saved = trySave { papayooRepository.editGame(gameId, edit) }
            screen.update { it.copy(saving = false, saved = saved, saveFailed = !saved) }
        }
    }

    private fun updateForm(change: (PapayooEditGameForm) -> PapayooEditGameForm) = form.update { it?.let(change) }

    private companion object {
        const val MAX_SCORE_DIGITS = 4
    }
}
